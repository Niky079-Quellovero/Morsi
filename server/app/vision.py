"""Transient Gemini-powered food photo analysis. Images are never persisted by Morsi."""
import base64, binascii, json, os, urllib.error, urllib.request
from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel, Field

router = APIRouter(prefix="/api/v1/vision", tags=["vision"])
_DEFAULT_MODEL = "gemini-3.5-flash-lite"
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

        foods.append({
            "name": name,
            "confidence": round(confidence, 2),
            "description": str(item.get("description", "")).strip()[:180],
            "ingredients": ingredients,
            "identity_type": str(item.get("identity_type", "dish")).strip()[:24],
            "brand": str(item.get("brand", "")).strip()[:80] or None,
            "search_query": str(item.get("search_query", name)).strip()[:120],
            "nutrition_per_100g": nutrition_values or None,
            "nutrition_confidence": round(nutrition_confidence, 2),
            "nutrition_note": str(item.get("nutrition_note", "")).strip()[:180],
        })
    dish_name = result.get("dish_name") if isinstance(result, dict) else None
    if dish_name is not None:
        dish_name = str(dish_name).strip()[:120] or None
    return {"dish_name": dish_name, "foods": foods, "message": str(result.get("message", "")).strip()[:240] if isinstance(result, dict) else ""}


@router.post("/analyze")
def analyze_food_photo(payload: FoodVisionRequest) -> dict:
    """Analyze one food photo using Gemini; no image or model response is stored."""
    api_key = os.getenv("GEMINI_API_KEY", "").strip()
    if not api_key:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail="Riconoscimento AI non configurato: aggiungi GEMINI_API_KEY al file .env del server.")
    image = _decode_image(payload)
    model = os.getenv("GEMINI_MODEL", _DEFAULT_MODEL).strip() or _DEFAULT_MODEL
    prompt = (
        "Sei il modulo di riconoscimento alimentare di Morsi. Identifica l'alimento o la pietanza "
        "visibile in primo piano. Una pietanza composta deve rimanere UN SOLO elemento: per esempio "
        "'pasta al pomodoro' o 'biscotto ripieno alla crema di cacao', non ingredienti separati. "
        "Se è chiaramente un prodotto confezionato, prova a riconoscere nome commerciale e marca "
        "solo se leggibili o visivamente inequivocabili; non inventare marche, codici a barre o "
        "identità precise. Imposta identity_type a packaged, dish o ingredient e search_query a "
        "una query breve utile per una futura ricerca in catalogo/web. Elenca in ingredients solo "
        "gli ingredienti distinguibili, senza inventare quelli nascosti. "
        "STIMA OBBLIGATORIAMENTE i valori nutrizionali medi per 100 g quando la tipologia di cibo "
        "lo consente: kcal, proteine, carboidrati e grassi. Per una pietanza generica usa una stima "
        "ragionevole basata sulla preparazione visibile e sugli ingredienti riconoscibili. Per un "
        "prodotto di marca non fingere di conoscere i valori esatti dalla sola confezione: se non "
        "hai dati affidabili, restituisci nutrition_per_100g null. Non stimare la quantità o il peso "
        "della porzione fotografata. nutrition_confidence deve riflettere quanto è attendibile la "
        "stima; nutrition_note deve chiarire che si tratta di una stima e quali incertezze esistono. "
        "Non restituire zero come sostituto di un dato sconosciuto. Usa nomi semplici in italiano. "
        "Ignora mani, persone, tavolo, piatti vuoti, posate e oggetti sullo sfondo. "
        "Rispondi esclusivamente con JSON: "
        '{"dish_name": string|null, "foods": [{"name": string, "confidence": number, '
        '"description": string, "identity_type": "packaged"|"dish"|"ingredient", '
        '"brand": string|null, "search_query": string, '
        '"nutrition_per_100g": {"kcal": number, "protein_g": number, "carbs_g": number, "fat_g": number}|null, '
        '"nutrition_confidence": number, "nutrition_note": string, '
        '"ingredients": [{"name": string, "confidence": number, "description": string}]}], '
        '"message": string}. Massimo 8 elementi e 20 ingredienti ciascuno.'
    )
    request_body = {"contents": [{"parts": [{"text": prompt}, {"inline_data": {"mime_type": payload.mime_type, "data": base64.b64encode(image).decode("ascii")}}]}], "generationConfig": {"temperature": 0.15, "maxOutputTokens": 1600, "responseMimeType": "application/json"}}
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
    request = urllib.request.Request(url, data=json.dumps(request_body).encode("utf-8"), headers={"Content-Type": "application/json", "x-goog-api-key": api_key}, method="POST")
    try:
        with urllib.request.urlopen(request, timeout=55) as response:
            provider_result = json.loads(response.read().decode("utf-8"))
        return _parse_food_result(_extract_model_text(provider_result))
    except urllib.error.HTTPError as exc:
        if exc.code == 429:
            raise HTTPException(status_code=503, detail="Limite temporaneo del servizio AI raggiunto. Riprova più tardi.") from exc
        if exc.code in (400, 401, 403, 404):
            raise HTTPException(status_code=502, detail="Il servizio AI ha rifiutato la richiesta. Controlla chiave, modello e disponibilità del piano gratuito.") from exc
        raise HTTPException(status_code=502, detail="Il servizio AI non è momentaneamente disponibile.") from exc
    except (urllib.error.URLError, TimeoutError):
        raise HTTPException(status_code=504, detail="Il servizio AI non ha risposto in tempo. Riprova.") from None
    except (json.JSONDecodeError, KeyError, TypeError, ValueError):
        raise HTTPException(status_code=502, detail="Il servizio AI ha restituito una risposta non leggibile.") from None
