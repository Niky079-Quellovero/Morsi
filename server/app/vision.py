"""Transient Gemini-powered food photo analysis. Images are never persisted by Morsi."""
import base64, binascii, json, os, urllib.error, urllib.request
from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel, Field
from app.auth import current_user
from app.models import User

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
        foods.append({"name": name, "confidence": round(confidence, 2), "description": str(item.get("description", "")).strip()[:180], "ingredients": ingredients})
    dish_name = result.get("dish_name") if isinstance(result, dict) else None
    if dish_name is not None:
        dish_name = str(dish_name).strip()[:120] or None
    return {"dish_name": dish_name, "foods": foods, "message": str(result.get("message", "")).strip()[:240] if isinstance(result, dict) else ""}


@router.post("/analyze")
def analyze_food_photo(payload: FoodVisionRequest, _user: User = Depends(current_user)) -> dict:
    """Analyze one food photo using Gemini; no image or model response is stored."""
    api_key = os.getenv("GEMINI_API_KEY", "").strip()
    if not api_key:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail="Riconoscimento AI non configurato: aggiungi GEMINI_API_KEY al file .env del server.")
    image = _decode_image(payload)
    model = os.getenv("GEMINI_MODEL", _DEFAULT_MODEL).strip() or _DEFAULT_MODEL
    prompt = (
        "Sei il modulo di riconoscimento alimentare di Morsi. Riconosci la pietanza completa "
        "visibile in primo piano come UN SOLO elemento principale: non trasformare una pietanza "
        "composta nei suoi componenti come se fossero piatti separati. Un biscotto ripieno va "
        "restituito come 'biscotto ripieno alla crema di cacao', non come due alimenti indipendenti. "
        "Una pasta al pomodoro va restituita come 'pasta al pomodoro'. Elenca in ingredients gli "
        "ingredienti distinguibili che compongono la pietanza, senza inventare ingredienti nascosti. "
        "Se nella foto ci sono più pietanze distinte, restituisci un elemento per ciascuna. Ignora "
        "mani, persone, tavolo, piatti vuoti, posate e oggetti sullo sfondo. Usa nomi semplici in "
        "italiano. Non stimare grammi, porzioni, calorie o macronutrienti. confidence è una stima "
        "indicativa tra 0 e 1. Rispondi esclusivamente con JSON: "
        '{"dish_name": string|null, "foods": [{"name": string, "confidence": number, '
        '"description": string, "ingredients": [{"name": string, "confidence": number, '
        '"description": string}]}], "message": string}. Massimo 8 pietanze e 20 ingredienti ciascuna.'
    )
    request_body = {"contents": [{"parts": [{"text": prompt}, {"inline_data": {"mime_type": payload.mime_type, "data": base64.b64encode(image).decode("ascii")}}]}], "generationConfig": {"temperature": 0.1, "maxOutputTokens": 1000, "responseMimeType": "application/json"}}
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
