"""Transient Gemini-powered food photo analysis with catalog enrichment."""
import base64, binascii, json, logging, os, time, urllib.error, urllib.request
from fastapi import APIRouter, HTTPException, status
from pydantic import BaseModel, Field

from app.open_food_facts import search_open_food_facts

logger = logging.getLogger("morsi.vision")
router = APIRouter(prefix="/api/v1/vision", tags=["vision"])
_DEFAULT_MODEL = "gemini-3.5-flash-lite"
_DEFAULT_FALLBACK_MODEL = "gemini-3.8-flash"
_MAX_IMAGE_BYTES = 6 * 1024 * 1024
_ALLOWED_MIME_TYPES = {"image/jpeg", "image/png", "image/webp"}


class FoodVisionRequest(BaseModel):
    image_base64: str = Field(min_length=100, max_length=9_000_000)
    mime_type: str = Field(default="image/jpeg", max_length=40)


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


def _parse_food_result(text: str) -> dict:
    cleaned = text.strip()
    if cleaned.startswith("```"):
        cleaned = cleaned.split("\n", 1)[-1].rsplit("```", 1)[0].strip()
    result = json.loads(cleaned)
    raw_foods = result.get("foods", []) if isinstance(result, dict) else []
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
        for ingredient in item.get("ingredients", [])[:20]:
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
            "catalog_matches": [],
        })
    dish_name = result.get("dish_name") if isinstance(result, dict) else None
    if dish_name is not None:
        dish_name = str(dish_name).strip()[:120] or None
    return {"dish_name": dish_name, "foods": foods, "message": str(result.get("message", "")).strip()[:240] if isinstance(result, dict) else ""}


def _enrich_packaged_foods(result: dict) -> dict:
    """Attach verified Open Food Facts matches to likely packaged products only."""
    for food in result.get("foods", []):
        food.setdefault("catalog_matches", [])
        if food.get("identity_type") != "packaged":
            continue
        query = " ".join(part for part in (food.get("brand"), food.get("search_query"), food.get("name")) if part)
        try:
            matches = search_open_food_facts(query, limit=8)
        except Exception as exc:
            logger.warning("Open Food Facts enrichment unavailable (%s)", type(exc).__name__)
            continue
        food["catalog_matches"] = matches[:5]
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


def _call_gemini(request_body: dict, api_key: str) -> dict:
    primary = os.getenv("GEMINI_MODEL", _DEFAULT_MODEL).strip() or _DEFAULT_MODEL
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
        "Sei il modulo di riconoscimento alimentare di Morsi. Identifica l'alimento o la pietanza "
        "visibile in primo piano. Una pietanza composta deve rimanere UN SOLO elemento: per esempio "
        "'pasta al pomodoro' o 'biscotto ripieno alla crema di cacao', non ingredienti separati. "
        "Se è chiaramente un prodotto confezionato, prova a riconoscere nome commerciale e marca "
        "solo se leggibili o visivamente inequivocabili; non inventare marche, codici a barre o "
        "identità precise. Imposta identity_type a packaged, dish o ingredient e search_query a "
        "una query breve utile per la ricerca in catalogo. Elenca in ingredients solo gli ingredienti "
        "distinguibili, senza inventare quelli nascosti. Per piatti generici stima valori medi per "
        "100 g (kcal, proteine, carboidrati e grassi) solo quando ragionevole. Per prodotti di marca "
        "non fingere valori esatti dalla sola confezione: lascia nutrition_per_100g null se non hai "
        "dati affidabili. Non stimare il peso della porzione fotografata. nutrition_confidence e "
        "nutrition_note devono descrivere l'incertezza. Non usare zero per dati sconosciuti. "
        "Usa nomi italiani semplici e ignora persone, tavolo, piatti vuoti e sfondo. Rispondi solo JSON: "
        '{"dish_name": string|null, "foods": [{"name": string, "confidence": number, '
        '"description": string, "identity_type": "packaged"|"dish"|"ingredient", '
        '"brand": string|null, "search_query": string, '
        '"nutrition_per_100g": {"kcal": number, "protein_g": number, "carbs_g": number, "fat_g": number}|null, '
        '"nutrition_confidence": number, "nutrition_note": string, '
        '"ingredients": [{"name": string, "confidence": number, "description": string}]}], '
        '"message": string}. Massimo 8 elementi e 20 ingredienti ciascuno.'
    )
    request_body = {
        "contents": [{"parts": [
            {"text": prompt},
            {"inline_data": {"mime_type": payload.mime_type, "data": base64.b64encode(image).decode("ascii")}},
        ]}],
        "generationConfig": {"temperature": 0.15, "maxOutputTokens": 1600, "responseMimeType": "application/json"},
    }
    provider_result = _call_gemini(request_body, api_key)
    try:
        parsed = _parse_food_result(_extract_model_text(provider_result))
    except (json.JSONDecodeError, KeyError, TypeError, ValueError) as exc:
        logger.warning("Gemini response could not be parsed: %s", type(exc).__name__)
        raise HTTPException(status_code=502, detail="Gemini ha restituito una risposta non leggibile. Riprova con un'altra foto.") from None
    return _enrich_packaged_foods(parsed)
