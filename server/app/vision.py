"""Transient Gemini-powered food photo analysis with catalog enrichment."""
import base64, binascii, json, logging, os, time, urllib.error, urllib.request
from fastapi import APIRouter, HTTPException, status
from pydantic import BaseModel, Field
from difflib import SequenceMatcher
import re

from app.open_food_facts import search_open_food_facts

logger = logging.getLogger("morsi.vision")
router = APIRouter(prefix="/api/v1/vision", tags=["vision"])
_DEFAULT_MODEL = "gemini-3.5-flash"
_DEFAULT_FALLBACK_MODEL = "gemini-3.8-flash"
_MAX_IMAGE_BYTES = 6 * 1024 * 1024
_ALLOWED_MIME_TYPES = {"image/jpeg", "image/png", "image/webp"}


class LocalFoodCandidate(BaseModel):
    id: str = Field(min_length=1, max_length=160)
    name: str = Field(min_length=1, max_length=120)
    brand: str | None = Field(default=None, max_length=80)
    category: str = Field(default="", max_length=80)
    calories_per_100: float = Field(ge=0, le=900)
    protein_per_100: float = Field(ge=0, le=100)
    carbohydrates_per_100: float = Field(ge=0, le=100)
    fat_per_100: float = Field(ge=0, le=100)
    measurement_unit: str = Field(default="G", max_length=8)
    data_source: str = Field(default="USER", max_length=32)
    is_user_created: bool = True
    grams_per_piece: float | None = Field(default=None, ge=0.1, le=500.0)


class FoodVisionRequest(BaseModel):
    image_base64: str = Field(min_length=100, max_length=9_000_000)
    mime_type: str = Field(default="image/jpeg", max_length=40)
    local_catalog: list[LocalFoodCandidate] = Field(default_factory=list, max_length=250)


def _decode_image(payload: FoodVisionRequest) -> bytes:
    if payload.mime_type not in _ALLOWED_MIME_TYPES:
        raise HTTPException(status_code=415, detail="Formato immagine non supportato.")
    try:
        image = base64.b64decode(payload.image_base64, validate=True)
    except (binascii.Error, ValueError):
        raise HTTPException(status_code=422, detail="Immagine non valida.")
    if not image or len(image) > _MAX_IMAGE_BYTES:
        raise HTTPException(status_code=413, detail="L'immagine supera il limite di 6 MB.")
    signatures = {"image/jpeg": image.startswith(b"\xff\xd8\xff"), "image/png": image.startswith(b"\x89PNG\r\n\x1a\n"), "image/webp": image.startswith(b"RIFF") and image[8:12] == b"WEBP"}
    if not signatures[payload.mime_type]:
        raise HTTPException(status_code=415, detail="Il contenuto non corrisponde al formato dichiarato.")
    return image


def _extract_model_text(response: dict) -> str:
    candidates = response.get("candidates") or []
    if not candidates:
        raise ValueError("Il modello non ha restituito risultati.")
    parts = candidates[0].get("content", {}).get("parts", [])
    text = "".join(part.get("text", "") for part in parts if isinstance(part, dict))
    if not text:
        raise ValueError("Risposta AI vuota.")
    return text



def _parse_json_text(text: str) -> dict:
    cleaned = text.strip()
    if cleaned.startswith("```"):
        cleaned = cleaned.split("\n", 1)[-1].rsplit("```", 1)[0].strip()
    if not cleaned.startswith("{"):
        start, end = cleaned.find("{"), cleaned.rfind("}")
        if start < 0 or end <= start:
            raise ValueError("La risposta non contiene un oggetto JSON.")
        cleaned = cleaned[start:end + 1]
    value = json.loads(cleaned)
    if not isinstance(value, dict):
        raise ValueError("La risposta JSON non è un oggetto.")
    return value


def _parse_food_result(text: str) -> dict:
    cleaned = text.strip()
    if cleaned.startswith("```"):
        cleaned = cleaned.split("\n", 1)[-1].rsplit("```", 1)[0].strip()
    result = json.loads(cleaned)
    raw_foods = result.get("foods", []) if isinstance(result, dict) else []
    if not isinstance(raw_foods, list):
        raw_foods = []
    foods = []
    for item in raw_foods[:8]:
        if not isinstance(item, dict):
            continue
        name = str(item.get("name", "")).strip()[:100]
        if not name:
            continue
        try:
            confidence = max(0.0, min(1.0, float(item.get("confidence", 0.5))))
        except (TypeError, ValueError):
            confidence = 0.5
        ingredients = []
        raw_ingredients = item.get("ingredients", [])
        if not isinstance(raw_ingredients, list):
            raw_ingredients = []
        for ingredient in raw_ingredients[:20]:
            if not isinstance(ingredient, dict):
                continue
            ingredient_name = str(ingredient.get("name", "")).strip()[:100]
            if not ingredient_name:
                continue
            try:
                ingredient_confidence = max(0.0, min(1.0, float(ingredient.get("confidence", 0.5))))
            except (TypeError, ValueError):
                ingredient_confidence = 0.5
            ingredients.append({"name": ingredient_name, "confidence": round(ingredient_confidence, 2), "description": str(ingredient.get("description", "")).strip()[:180]})

        nutrition = item.get("nutrition_per_100g")
        nutrition_values = {}
        if isinstance(nutrition, dict):
            limits = {"kcal": 900.0, "protein_g": 100.0, "carbs_g": 100.0, "fat_g": 100.0}
            for key, maximum in limits.items():
                try:
                    value = float(nutrition[key])
                    if 0.0 <= value <= maximum:
                        nutrition_values[key] = round(value, 1)
                except (KeyError, TypeError, ValueError):
                    continue
        if len(nutrition_values) != 4:
            nutrition_values = {}
        try:
            nutrition_confidence = max(0.0, min(1.0, float(item.get("nutrition_confidence", 0.0))))
        except (TypeError, ValueError):
            nutrition_confidence = 0.0
        try:
            grams_per_piece = float(item.get("grams_per_piece"))
            if not 0.1 <= grams_per_piece <= 500.0:
                grams_per_piece = None
        except (TypeError, ValueError):
            grams_per_piece = None

        identity_type = str(item.get("identity_type", "dish")).strip().lower()
        if identity_type not in {"packaged", "dish", "ingredient"}:
            identity_type = "dish"
        foods.append({
            "name": name,
            "confidence": round(confidence, 2),
            "description": str(item.get("description", "")).strip()[:180],
            "ingredients": ingredients,
            "identity_type": identity_type,
            "brand": str(item.get("brand", "")).strip()[:80] or None,
            "search_query": str(item.get("search_query", name)).strip()[:120] or name,
            "nutrition_per_100g": nutrition_values or None,
            "nutrition_confidence": round(nutrition_confidence, 2),
            "nutrition_note": str(item.get("nutrition_note", "")).strip()[:180],
            "nutrition_source": "ai_estimate",
            "grams_per_piece": round(grams_per_piece, 2) if grams_per_piece is not None else None,
            "local_matches": [],
            "catalog_matches": [],
        })
    dish_name = result.get("dish_name") if isinstance(result, dict) else None
    if dish_name is not None:
        dish_name = str(dish_name).strip()[:120] or None
    return {"dish_name": dish_name, "foods": foods, "message": str(result.get("message", "")).strip()[:240] if isinstance(result, dict) else ""}



def _estimate_missing_nutrition(
    result: dict, api_key: str, image: bytes | None = None, mime_type: str = "image/jpeg"
) -> None:
    """Make a second, image-aware estimation pass when the vision response omitted macros."""
    missing = [
        {"index": index, "name": food.get("name", ""), "description": food.get("description", ""),
         "ingredients": [item.get("name", "") for item in food.get("ingredients", [])]}
        for index, food in enumerate(result.get("foods", []))
        if not isinstance(food.get("nutrition_per_100g"), dict)
    ]
    if not missing:
        return
    prompt = (
        "Stima in modo prudente i valori nutrizionali medi per 100 g degli alimenti elencati. "
        "Usa il nome, la descrizione e gli ingredienti visibili; non stimare la quantità presente nella foto. "
        "Fornisci comunque la migliore stima ragionevole per kcal, proteine, carboidrati e grassi. "
        "Indica confidenza bassa quando mancano informazioni e spiega le ipotesi. Non inventare dati "
        "di etichetta. Rispondi solo JSON: {\"foods\":[{\"index\":number,"
        "\"nutrition_per_100g\":{\"kcal\":number,\"protein_g\":number,"
        "\"carbs_g\":number,\"fat_g\":number},\"confidence\":number,\"note\":string}]}. "
        f"Alimenti: {json.dumps(missing, ensure_ascii=False)}"
    )
    try:
        response = _call_gemini({
            "contents": [{"parts": (
                ([{"inline_data": {"mime_type": mime_type, "data": base64.b64encode(image).decode("ascii")}}] if image else [])
                + [{"text": prompt}]
            )}],
            "generationConfig": {"temperature": 0.2, "maxOutputTokens": 700, "responseMimeType": "application/json"},
        }, api_key)
        estimates = _parse_json_text(_extract_model_text(response))
        for estimate in estimates.get("foods", []) if isinstance(estimates, dict) else []:
            if not isinstance(estimate, dict):
                continue
            raw_index = estimate.get("index")
            if not isinstance(raw_index, (int, float)) or int(raw_index) != raw_index:
                continue
            index = int(raw_index)
            if index < 0 or index >= len(result.get("foods", [])):
                continue
            nutrition = estimate.get("nutrition_per_100g")
            if not isinstance(nutrition, dict):
                continue
            limits = {"kcal": 900.0, "protein_g": 100.0, "carbs_g": 100.0, "fat_g": 100.0}
            clean = {}
            for key, maximum in limits.items():
                try:
                    value = float(nutrition[key])
                    if 0 <= value <= maximum:
                        clean[key] = round(value, 1)
                except (KeyError, TypeError, ValueError):
                    pass
            if len(clean) == 4:
                food = result["foods"][index]
                food["nutrition_per_100g"] = clean
                try:
                    food["nutrition_confidence"] = max(0.1, min(0.65, float(estimate.get("confidence", 0.4))))
                except (TypeError, ValueError):
                    food["nutrition_confidence"] = 0.4
                food["nutrition_note"] = str(estimate.get("note") or "Stima AI indicativa per 100 g; valori da verificare.")[:180]
                food["nutrition_source"] = "ai_estimate"
    except (HTTPException, ValueError, json.JSONDecodeError) as exc:
        logger.warning("Fallback nutrition estimation unavailable (%s)", type(exc).__name__)


def _normalize_match_text(value: str) -> str:
    value = value.lower().replace("'", " ")
    value = re.sub(r"[^a-z0-9àèéìòù]+", " ", value)
    return " ".join(value.split())


def _match_local_catalog(result: dict, candidates: list[LocalFoodCandidate]) -> dict:
    """Compare the identified food with the device catalog before external lookup."""
    for food in result.get("foods", []):
        identity = _normalize_match_text(" ".join(filter(None, [
            food.get("name", ""), food.get("brand", ""), food.get("search_query", "")
        ])))
        if not identity:
            continue
        identity_tokens = set(identity.split())
        explicitly_matched = list(food.get("local_matches") or [])
        explicitly_matched_ids = {str(item.get("id")) for item in explicitly_matched if isinstance(item, dict)}
        scored = []
        for candidate in candidates:
            candidate_name = _normalize_match_text(" ".join(filter(None, [
                candidate.name, candidate.brand or ""
            ])))
            if not candidate_name:
                continue
            candidate_tokens = set(candidate_name.split())
            overlap = len(identity_tokens & candidate_tokens) / max(1, len(identity_tokens | candidate_tokens))
            similarity = SequenceMatcher(None, identity, candidate_name).ratio()
            score = max(similarity, overlap)
            if candidate_name in identity or identity in candidate_name:
                score = max(score, 0.82)
            if score >= 0.56 and candidate.id not in explicitly_matched_ids:
                scored.append((candidate.is_user_created, score, candidate))
        scored.sort(key=lambda item: (item[0], item[1]), reverse=True)
        food["local_matches"] = explicitly_matched + [
            {
                "id": item.id,
                "name": item.name,
                "brand": item.brand,
                "category": item.category,
                "calories_per_100": item.calories_per_100,
                "protein_per_100": item.protein_per_100,
                "carbohydrates_per_100": item.carbohydrates_per_100,
                "fat_per_100": item.fat_per_100,
                "measurement_unit": item.measurement_unit,
                "data_source": item.data_source,
                "is_user_created": item.is_user_created,
                "grams_per_piece": item.grams_per_piece,
                "match_confidence": round(score, 2),
            }
            for is_user, score, item in scored[:4]
        ]
    return result



def _candidate_payload(candidate: LocalFoodCandidate) -> dict:
    return {
        "id": candidate.id,
        "name": candidate.name,
        "brand": candidate.brand,
        "category": candidate.category,
        "calories_per_100": candidate.calories_per_100,
        "protein_per_100": candidate.protein_per_100,
        "carbohydrates_per_100": candidate.carbohydrates_per_100,
        "fat_per_100": candidate.fat_per_100,
        "measurement_unit": candidate.measurement_unit,
        "data_source": candidate.data_source,
        "is_user_created": candidate.is_user_created,
        "grams_per_piece": candidate.grams_per_piece,
    }


def _refine_identity_and_match_catalog(
    result: dict, image: bytes, payload: FoodVisionRequest, api_key: str
) -> dict:
    """Second visual pass: explicitly classify each item and compare it with saved foods."""
    foods = result.get("foods", [])
    if not foods:
        return result

    candidates = sorted(
        payload.local_catalog,
        key=lambda item: (item.is_user_created, item.name.casefold()),
        reverse=True,
    )
    candidate_by_id = {item.id: item for item in candidates}
    prompt = (
        "Sei il secondo passaggio di riconoscimento di Morsi. Guarda attentamente la STESSA FOTO "
        "e confrontala esplicitamente con il catalogo locale fornito. Per ogni alimento identificato "
        "decidi: (A) è un prodotto confezionato/commerciale identificabile, (B) è un piatto preparato, "
        "oppure (C) è un ingrediente generico. Non chiamare 'biscotto al cacao' un prodotto commerciale "
        "specifico se confezione, forma, logo o altri indizi consentono di riconoscere marca e variante. "
        "Se un alimento della foto corrisponde chiaramente a una voce del catalogo, restituisci il suo ID "
        "esatto. Dai priorità assoluta alle voci create dall'utente, ma non forzare corrispondenze vaghe. "
        "Se non sei sicuro, candidate_id deve essere null. Per i prodotti confezionati, restituisci il "
        "nome commerciale e la marca solo se supportati dagli indizi visivi; la ricerca web verrà fatta "
        "in un passaggio successivo. Per piatti come pasta al pomodoro o hamburger preparato, non inventare "
        "un prodotto commerciale. Mantieni un piatto composto come un solo alimento. Rispondi solo JSON "
        "con questa forma: {\"foods\":[{\"index\":0,\"identity_type\":\"packaged\"|\"dish\"|\"ingredient\","
        "\"product_name\":string|null,\"brand\":string|null,\"search_query\":string|null,"
        "\"candidate_id\":string|null,\"match_confidence\":number,\"reason\":string}]}. "
        "Alimenti già riconosciuti: "
        + json.dumps([
            {"index": index, "name": item.get("name"), "description": item.get("description"),
             "brand": item.get("brand"), "identity_type": item.get("identity_type")}
            for index, item in enumerate(foods)
        ], ensure_ascii=False)
        + "\nCatalogo locale (le voci 'create da te' hanno priorità): "
        + json.dumps([_candidate_payload(item) for item in candidates], ensure_ascii=False)
    )
    try:
        response = _call_gemini({
            "contents": [{"parts": [
                {"inline_data": {"mime_type": payload.mime_type, "data": base64.b64encode(image).decode("ascii")}},
                {"text": prompt},
            ]}],
            "generationConfig": {"temperature": 0.1, "maxOutputTokens": 1200, "responseMimeType": "application/json"},
        }, api_key)
        refined = _parse_json_text(_extract_model_text(response))
        refined_foods = refined.get("foods", []) if isinstance(refined, dict) else []
        for item in refined_foods:
            if not isinstance(item, dict):
                continue
            raw_index = item.get("index")
            if not isinstance(raw_index, (int, float)) or int(raw_index) != raw_index:
                continue
            index = int(raw_index)
            if index < 0 or index >= len(foods):
                continue
            food = foods[index]
            identity_type = str(item.get("identity_type") or "").lower()
            if identity_type in {"packaged", "dish", "ingredient"}:
                food["identity_type"] = identity_type
            product_name = str(item.get("product_name") or "").strip()
            brand = str(item.get("brand") or "").strip()
            search_query = str(item.get("search_query") or "").strip()
            if product_name and food["identity_type"] == "packaged":
                food["name"] = product_name[:100]
                food["search_query"] = (search_query or product_name)[:120]
                if brand:
                    food["brand"] = brand[:80]
            candidate_id = item.get("candidate_id")
            try:
                confidence = max(0.0, min(1.0, float(item.get("match_confidence", 0.0))))
            except (TypeError, ValueError):
                confidence = 0.0
            candidate = candidate_by_id.get(str(candidate_id)) if candidate_id else None
            if candidate and confidence >= 0.70:
                match = _candidate_payload(candidate)
                match["match_confidence"] = round(confidence, 2)
                food["local_matches"] = [match]
                food["name"] = candidate.name
                food["brand"] = candidate.brand
                food["nutrition_per_100g"] = {
                    "kcal": round(candidate.calories_per_100, 1),
                    "protein_g": round(candidate.protein_per_100, 1),
                    "carbs_g": round(candidate.carbohydrates_per_100, 1),
                    "fat_g": round(candidate.fat_per_100, 1),
                }
                food["nutrition_confidence"] = confidence
                food["nutrition_note"] = "Valori recuperati dal tuo catalogo locale."
                food["nutrition_source"] = "local_catalog"
                food["local_catalog_match"] = True
                food["identity_type"] = "ingredient" if candidate.category.lower() == "ingredienti" else food["identity_type"]
            food["identity_reason"] = str(item.get("reason") or "")[:180]
    except (HTTPException, ValueError, json.JSONDecodeError, TypeError) as exc:
        logger.warning("Visual catalog comparison unavailable (%s); using deterministic matching", type(exc).__name__)

    # Always retain deterministic near-matches as a fallback, without replacing an explicit visual match.
    _match_local_catalog(result, candidates)
    return result


def _search_packaged_product(food: dict, api_key: str) -> None:
    """Use Google Search grounding only for likely commercial packaged products."""
    query = " ".join(filter(None, [
        food.get("brand"), food.get("search_query"), food.get("name")
    ])).strip()
    if not query:
        return
    prompt = (
        "Verifica questo prodotto alimentare commerciale identificato da una foto. Usa Google Search "
        "per cercare nome esatto, marca e variante. Dai priorità al sito ufficiale del produttore e a "
        "schede prodotto affidabili; confronta il risultato con il prodotto descritto. Non confondere "
        "varianti simili. Se non trovi una corrispondenza attendibile, matched_product=false. Se la trovi, "
        "restituisci nome commerciale preciso, marca e query breve per Open Food Facts. Riporta valori "
        "per 100 g solo se trovati in una fonte affidabile e riferiti esattamente alla stessa variante; "
        "altrimenti nutrition_per_100g=null. Non inventare codici a barre o dati. Rispondi solo JSON: "
        '{"matched_product": boolean, "name": string|null, "brand": string|null, '
        '"search_query": string, "nutrition_per_100g": {"kcal": number, "protein_g": number, '
        '"carbs_g": number, "fat_g": number}|null, "nutrition_note": string, '
        '"grams_per_piece": number|null}. '
        "Se trovi peso netto e numero di pezzi sulla confezione o in una scheda ufficiale, calcola "
        "il peso unitario dividendo il peso netto per il numero di pezzi. In alternativa usa un peso "
        "unitario dichiarato da una fonte attendibile. Non dedurre il peso dalla sola foto e non inventarlo. "
        f"Prodotto da verificare: {query}. Descrizione visiva: {food.get('description', '')}."
    )
    request_body = {
        "contents": [{"parts": [{"text": prompt}]}],
        "tools": [{"google_search": {}}],
        "generationConfig": {"temperature": 0.1, "maxOutputTokens": 900},
    }
    try:
        # Use the model currently documented for Google Search grounding. Keep the
        # primary image/nutrition model independently configurable as Gemini 3.5 Flash.
        search_model = os.getenv("GEMINI_SEARCH_MODEL", _DEFAULT_FALLBACK_MODEL).strip() or _DEFAULT_FALLBACK_MODEL
        response = _call_gemini(request_body, api_key, preferred_model=search_model)
        candidate = (response.get("candidates") or [{}])[0]
        grounding = candidate.get("groundingMetadata") or candidate.get("grounding_metadata")
        if not isinstance(grounding, dict) or not grounding.get("groundingChunks"):
            food["web_lookup"] = "search_not_performed"
            return
        verified = _parse_json_text(_extract_model_text(response))
        if not isinstance(verified, dict) or verified.get("matched_product") is not True:
            food["web_lookup"] = "no_reliable_match"
            return
        verified_name = str(verified.get("name") or "").strip()
        verified_brand = str(verified.get("brand") or "").strip()
        if not verified_name:
            food["web_lookup"] = "no_reliable_match"
            return
        if verified_name:
            food["name"] = verified_name[:100]
        if verified_brand:
            food["brand"] = verified_brand[:80]
        food["search_query"] = str(verified.get("search_query") or verified_name or query)[:120]
        try:
            grams_per_piece = float(verified.get("grams_per_piece"))
            if 0.1 <= grams_per_piece <= 500.0:
                food["grams_per_piece"] = round(grams_per_piece, 2)
        except (TypeError, ValueError):
            pass
        nutrition = verified.get("nutrition_per_100g")
        if isinstance(nutrition, dict):
            limits = {"kcal": 900.0, "protein_g": 100.0, "carbs_g": 100.0, "fat_g": 100.0}
            clean = {}
            for key, maximum in limits.items():
                try:
                    value = float(nutrition[key])
                    if 0 <= value <= maximum:
                        clean[key] = round(value, 1)
                except (KeyError, TypeError, ValueError):
                    pass
            if len(clean) == 4:
                food["nutrition_per_100g"] = clean
                food["nutrition_confidence"] = max(food.get("nutrition_confidence", 0.0), 0.95)
                food["nutrition_note"] = str(verified.get("nutrition_note") or "Valori trovati per la variante identificata; controlla la confezione.")[:180]
                food["nutrition_source"] = "web_verified"
        food["web_sources"] = [
            {"title": str((chunk.get("web") or {}).get("title") or "")[:120],
             "url": str((chunk.get("web") or {}).get("uri") or "")[:500]}
            for chunk in grounding.get("groundingChunks", [])
            if isinstance(chunk, dict) and isinstance(chunk.get("web"), dict)
            and str((chunk.get("web") or {}).get("uri") or "").startswith("https://")
        ][:5]
        entry_point = grounding.get("searchEntryPoint") or {}
        food["web_search_entry_point"] = str(entry_point.get("renderedContent") or "")[:12000]
        food["web_search_queries"] = grounding.get("webSearchQueries", [])[:5]
        food["web_lookup"] = "verified_product"
    except (HTTPException, ValueError, json.JSONDecodeError) as exc:
        logger.warning("Grounded product lookup unavailable (%s)", type(exc).__name__)
        food["web_lookup"] = "unavailable"


def _enrich_packaged_foods(result: dict) -> dict:
    """Attach verified Open Food Facts matches to likely packaged products only."""
    for food in result.get("foods", []):
        food.setdefault("catalog_matches", [])
        if food.get("identity_type") != "packaged" or food.get("local_catalog_match"):
            continue
        query = " ".join(part for part in (food.get("brand"), food.get("search_query"), food.get("name")) if part)
        try:
            matches = search_open_food_facts(query, limit=8)
        except Exception as exc:
            logger.warning("Open Food Facts enrichment unavailable (%s)", type(exc).__name__)
            continue
        normalized_query = _normalize_match_text(query)
        requested_brand = _normalize_match_text(str(food.get("brand") or ""))
        query_product_tokens = set(normalized_query.split()) - set(requested_brand.split())
        query_product = " ".join(token for token in normalized_query.split() if token not in set(requested_brand.split()))
        relevant = []
        for match in matches:
            product_name = _normalize_match_text(str(match.get("name") or ""))
            product_brand = _normalize_match_text(str(match.get("brand") or ""))
            product_tokens = set(product_name.split())
            overlap = len(query_product_tokens & product_tokens) / max(1, len(query_product_tokens | product_tokens))
            similarity = SequenceMatcher(None, query_product, product_name).ratio()
            brand_confirmed = bool(requested_brand and (
                requested_brand in product_brand or requested_brand in product_name
            ))
            score = max(similarity, overlap, 0.9 if brand_confirmed and max(similarity, overlap) >= 0.30 else 0.0)
            if score >= 0.42:
                relevant.append((score, match))
        relevant.sort(key=lambda item: item[0], reverse=True)
        food["catalog_matches"] = [match for _, match in relevant[:5]]
    return result


def _generate_content(model: str, request_body: dict, api_key: str) -> dict:
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
    request = urllib.request.Request(
        url,
        data=json.dumps(request_body).encode("utf-8"),
        headers={"Content-Type": "application/json", "x-goog-api-key": api_key},
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=28) as response:
        return json.loads(response.read().decode("utf-8"))


def _call_gemini(request_body: dict, api_key: str, preferred_model: str | None = None) -> dict:
    primary = (preferred_model or os.getenv("GEMINI_MODEL", _DEFAULT_MODEL)).strip() or _DEFAULT_MODEL
    fallback = os.getenv("GEMINI_FALLBACK_MODEL", _DEFAULT_FALLBACK_MODEL).strip() or _DEFAULT_FALLBACK_MODEL
    models = [primary] + ([fallback] if fallback != primary else [])
    last_error = None

    for model_index, model in enumerate(models):
        for attempt in range(2):
            try:
                return _generate_content(model, request_body, api_key)
            except urllib.error.HTTPError as exc:
                body = exc.read().decode("utf-8", errors="replace")[:1200]
                logger.warning("Gemini request failed: model=%s status=%s attempt=%s body=%s", model, exc.code, attempt + 1, body)
                last_error = (exc.code, body)
                if exc.code in (429, 503) and attempt == 0:
                    time.sleep(1.5)
                    continue
                if exc.code == 404 and model_index + 1 < len(models):
                    break
                if exc.code in (429, 503) and model_index + 1 < len(models):
                    break
                if exc.code in (400, 401, 403):
                    raise HTTPException(status_code=502, detail=f"Google Gemini ha rifiutato la richiesta (HTTP {exc.code}). Verifica chiave API, modello e autorizzazioni.") from exc
                if exc.code == 404:
                    raise HTTPException(status_code=502, detail=f"Modello Gemini non disponibile (HTTP 404). Verifica GEMINI_MODEL; è stato provato anche il modello alternativo se configurato.") from exc
                if exc.code in (429, 503):
                    raise HTTPException(status_code=503, detail="Gemini è temporaneamente sovraccarico o ha raggiunto il limite di richieste. Riprova tra poco.") from exc
                raise HTTPException(status_code=502, detail=f"Gemini non è riuscito a completare l'analisi (HTTP {exc.code}).") from exc
            except (urllib.error.URLError, TimeoutError) as exc:
                logger.warning("Gemini connection failed: model=%s attempt=%s error=%s", model, attempt + 1, type(exc).__name__)
                last_error = (503, "")
                if attempt == 0:
                    time.sleep(1.0)
                    continue
                if model_index + 1 < len(models):
                    break
                raise HTTPException(status_code=503, detail="Non è stato possibile raggiungere Gemini dopo un nuovo tentativo.") from exc
            except (json.JSONDecodeError, UnicodeDecodeError) as exc:
                logger.warning("Gemini returned invalid JSON: model=%s", model)
                raise HTTPException(status_code=502, detail="Gemini ha restituito una risposta non leggibile.") from exc

    code = last_error[0] if last_error else 503
    raise HTTPException(status_code=503, detail=f"Nessun modello Gemini disponibile (ultimo errore HTTP {code}).")


@router.get("/status")
def vision_status() -> dict[str, object]:
    """Expose safe diagnostics without revealing API credentials."""
    return {
        "configured": bool(os.getenv("GEMINI_API_KEY", "").strip()),
        "model": os.getenv("GEMINI_MODEL", _DEFAULT_MODEL).strip() or _DEFAULT_MODEL,
        "fallback_model": os.getenv("GEMINI_FALLBACK_MODEL", _DEFAULT_FALLBACK_MODEL).strip() or _DEFAULT_FALLBACK_MODEL,
        "search_model": os.getenv("GEMINI_SEARCH_MODEL", _DEFAULT_FALLBACK_MODEL).strip() or _DEFAULT_FALLBACK_MODEL,
        "provider": "Google Gemini Developer API",
    }


@router.post("/analyze")
def analyze_food_photo(payload: FoodVisionRequest) -> dict:
    """Analyze one food photo using Gemini; no image or model response is stored."""
    api_key = os.getenv("GEMINI_API_KEY", "").strip()
    if not api_key:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail="Riconoscimento AI non configurato: aggiungi GEMINI_API_KEY al file .env del server.")
    image = _decode_image(payload)
    prompt = (
        "Sei il motore nutrizionale di Morsi. Analizza attentamente la foto e segui questa procedura: "
        "1) identifica ciò che è realmente visibile e distingui confezione commerciale, piatto preparato "
        "e ingrediente singolo; 2) se è confezionato, leggi con attenzione loghi, scritte, marchi e nome della variante "
        "sulla confezione; usa anche simboli e grafica distintiva per identificare il prodotto preciso, senza inventare dettagli; "
        "3) se è un piatto (per esempio pasta al pomodoro "
        "o hamburger di pollo), descrivilo in modo specifico ma NON trasformarlo in un prodotto commerciale; "
        "4) stima SEMPRE kcal, proteine, carboidrati e grassi medi per 100 g per ogni alimento riconoscibile, "
        "anche quando l'identità commerciale non è certa. Usa composizioni tipiche e ciò che è visibile; "
        "indica confidenza realistica e spiega le ipotesi. Non usare zero per dati sconosciuti e non lasciare "
        "i valori nulli solo perché non sono perfettamente certi: fornisci la migliore stima ragionevole; "
        "5) per i prodotti confezionati i valori sono provvisori e saranno verificati dopo tramite ricerca "
        "web e cataloghi. Non stimare il peso della porzione fotografata. Una pietanza composta deve restare "
        "UN SOLO elemento con gli ingredienti distinguibili elencati a parte. Usa nomi italiani precisi e "
        "non descrizioni vaghe quando gli indizi permettono un'identificazione più specifica. "
        "Per prodotti confezionati, indica grams_per_piece SOLO se la confezione mostra chiaramente peso netto e numero di pezzi "
        "oppure il peso unitario; ricavalo matematicamente. Per gli altri alimenti lascia null e non inventare un peso. "
        "Rispondi solo JSON: "
        '{"dish_name": string|null, "foods": [{"name": string, "confidence": number, '
        '"description": string, "identity_type": "packaged"|"dish"|"ingredient", '
        '"brand": string|null, "search_query": string, '
        '"nutrition_per_100g": {"kcal": number, "protein_g": number, "carbs_g": number, "fat_g": number}|null, '
        '"nutrition_confidence": number, "nutrition_note": string, "grams_per_piece": number|null, '
        '"ingredients": [{"name": string, "confidence": number, "description": string}]}], '
        '"message": string}. Massimo 8 elementi e 20 ingredienti ciascuno.'
    )
    if payload.local_catalog:
        catalog_lines = [
            f"- {item.name}" + (f" | marca: {item.brand}" if item.brand else "")
            + (" | alimento creato da te" if item.is_user_created else " | voce gia salvata")
            for item in payload.local_catalog[:250]
        ]
        prompt += (
            "\n\nCATALOGO LOCALE DA CONFRONTARE PRIMA DI QUALSIASI RICERCA ESTERNA:\n"
            + "\n".join(catalog_lines)
            + "\nSe riconosci con buona sicurezza uno degli alimenti elencati, usa il suo nome esatto. "
              "Dai priorita alle voci create dall'utente. Non scegliere una voce solo per somiglianza vaga: "
              "se non corrisponde davvero a cio che si vede, mantieni una nuova identificazione."
        )
    request_body = {
        "contents": [{"parts": [
            {"inline_data": {"mime_type": payload.mime_type, "data": base64.b64encode(image).decode("ascii")}},
            {"text": prompt},
        ]}],
        "generationConfig": {"temperature": 0.15, "maxOutputTokens": 1600, "responseMimeType": "application/json"},
    }
    provider_result = _call_gemini(request_body, api_key)
    try:
        parsed = _parse_food_result(_extract_model_text(provider_result))
    except (json.JSONDecodeError, KeyError, TypeError, ValueError) as exc:
        logger.warning("Gemini response could not be parsed: %s", type(exc).__name__)
        raise HTTPException(status_code=502, detail="Gemini ha restituito una risposta non leggibile. Riprova con un'altra foto.") from None
    # Compare against the local catalog only when there is actually something to compare.
    # An unconditional second Gemini call adds latency and failure surface to every photo.
    if payload.local_catalog:
        parsed = _refine_identity_and_match_catalog(parsed, image, payload, api_key)
    else:
        _match_local_catalog(parsed, [])
    _estimate_missing_nutrition(parsed, api_key, image=image, mime_type=payload.mime_type)
    for food in parsed.get("foods", []):
        if food.get("identity_type") == "packaged" and not food.get("local_catalog_match"):
            _search_packaged_product(food, api_key)
    return _enrich_packaged_foods(parsed)
