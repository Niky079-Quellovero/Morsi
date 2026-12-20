"""Transient Gemini-powered food photo analysis. Images are never persisted by Morsi."""
import base64
import binascii
import json
import os
import urllib.error
import urllib.request

from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel, Field

from app.auth import current_user
from app.models import User

router = APIRouter(prefix="/api/v1/vision", tags=["vision"])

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
    signatures = {
        "image/jpeg": image.startswith(b"\xff\xd8\xff"),
        "image/png": image.startswith(b"\x89PNG\r\n\x1a\n"),
        "image/webp": image.startswith(b"RIFF") and image[8:12] == b"WEBP",
    }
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
        description = str(item.get("description", "")).strip()[:180]
        foods.append({
            "name": name,
            "confidence": round(confidence, 2),
            "description": description,
        })
    dish_name = result.get("dish_name") if isinstance(result, dict) else None
    if dish_name is not None:
        dish_name = str(dish_name).strip()[:120] or None
    return {
        "dish_name": dish_name,
        "foods": foods,
        "message": str(result.get("message", "")).strip()[:240] if isinstance(result, dict) else "",
    }


@router.post("/analyze")
def analyze_food_photo(
    payload: FoodVisionRequest,
    _user: User = Depends(current_user),
) -> dict:
    """Analyze one food photo using Gemini; no image or model response is stored."""
    api_key = os.getenv("GEMINI_API_KEY", "").strip()
    if not api_key:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Riconoscimento AI non configurato: aggiungi GEMINI_API_KEY al file .env del server.",
        )

    image = _decode_image(payload)
    model = os.getenv("GEMINI_MODEL", "gemini-2.5-flash-lite").strip() or "gemini-2.5-flash-lite"
    prompt = (
        "Sei il modulo di riconoscimento alimentare di Morsi. Analizza la foto e identifica SOLO "
        "gli alimenti e le pietanze realmente visibili, dando priorità al cibo in primo piano. "
        "Ignora mani, persone, tavolo, piatti vuoti, posate, confezioni e oggetti sullo sfondo. "
        "Non inventare ingredienti nascosti: elenca un ingrediente solo se è visivamente "
        "riconoscibile. Se vedi una pietanza composta, indica il nome della pietanza e gli "
        "ingredienti distinguibili separatamente. Usa nomi semplici in italiano. Se non è "
        "visibile cibo con sufficiente chiarezza, restituisci foods vuoto. "
        "Non stimare grammi, porzioni, calorie o macronutrienti: una singola foto non consente "
        "una misura affidabile. confidence è una stima indicativa tra 0 e 1, non una probabilità "
        "calibrata. Rispondi esclusivamente con JSON: "
        '{"dish_name": string|null, "foods": [{"name": string, "confidence": number, '
        '"description": string}], "message": string}. Massimo 8 alimenti.'
    )
    request_body = {
        "contents": [{
            "parts": [
                {"text": prompt},
                {"inline_data": {
                    "mime_type": payload.mime_type,
                    "data": base64.b64encode(image).decode("ascii"),
                }},
            ]
        }],
        "generationConfig": {
            "temperature": 0.1,
            "maxOutputTokens": 700,
            "responseMimeType": "application/json",
        },
    }
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
    request = urllib.request.Request(
        url,
        data=json.dumps(request_body).encode("utf-8"),
        headers={"Content-Type": "application/json", "x-goog-api-key": api_key},
        method="POST",
    )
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
