"""Open Food Facts search adapter used by the Morsi API."""
from __future__ import annotations

import json
import threading
import time
from urllib.parse import urlencode
from urllib.request import Request, urlopen

from fastapi import HTTPException

_SEARCH_URL = "https://search.openfoodfacts.org/search"
_USER_AGENT = "Morsi/0.5.0 (https://github.com/Niky079-Quellovero/Morsi)"
_CACHE_TTL_SECONDS = 600
_CACHE: dict[str, tuple[float, list[dict[str, object]]]] = {}
_CACHE_LOCK = threading.Lock()
_HIDDEN_TERMS = ("baby", "infant", "toddler", "pediatric", "junior", "stage 1", "stage 2")


def _number(value: object) -> float | None:
    try:
        if value is None or value == "":
            return None
        parsed = float(value)
        return parsed if parsed >= 0 else None
    except (TypeError, ValueError):
        return None


def normalize_product(hit: dict[str, object]) -> dict[str, object] | None:
    """Convert one Search-a-licious hit into Morsi's stable food shape."""
    source = hit.get("_source")
    product = source if isinstance(source, dict) else hit

    code = str(product.get("code") or product.get("_id") or "").strip()
    italian_name = str(
        product.get("product_name_it")
        or product.get("generic_name_it")
        or ""
    ).strip()
    name = str(
        italian_name
        or product.get("product_name")
        or product.get("generic_name")
        or ""
    ).strip()
    if not code or not name:
        return None
    normalized_name = name.casefold()
    if any(term in normalized_name for term in _HIDDEN_TERMS):
        return None

    countries = product.get("countries_tags") or []
    if isinstance(countries, str):
        countries = countries.split(",")
    is_italian_market = any(
        str(country).casefold() in {"en:italy", "italy", "it"}
        for country in countries
    )
    languages = product.get("languages_tags") or []
    if isinstance(languages, str):
        languages = languages.split(",")
    has_italian_language = (
        str(product.get("lang") or "").casefold() in {"it", "italian", "en:italian"}
        or any(str(language).casefold() in {"en:italian", "it", "italian"} for language in languages)
    )
    # Keep Italian-market products and Italian-language records. This allows
    # common foods such as banana even when their origin is not Italy.
    if not is_italian_market and not italian_name and not has_italian_language:
        return None

    nutriments = product.get("nutriments") or {}
    if not isinstance(nutriments, dict):
        return None

    basis = "100g"
    unit = "G"
    suffix = "100g"
    values = {
        key: _number(nutriments.get(f"{field}_{suffix}"))
        for key, field in (
            ("calories_per_100", "energy-kcal"),
            ("protein_per_100", "proteins"),
            ("carbohydrates_per_100", "carbohydrates"),
            ("fat_per_100", "fat"),
        )
    }

    if values["calories_per_100"] is None:
        energy_kj = _number(nutriments.get("energy-kj_100g"))
        if energy_kj is not None:
            values["calories_per_100"] = energy_kj / 4.184

    if any(value is None for value in values.values()):
        basis = "100ml"
        unit = "ML"
        values = {
            key: _number(nutriments.get(f"{field}_100ml"))
            for key, field in (
                ("calories_per_100", "energy-kcal"),
                ("protein_per_100", "proteins"),
                ("carbohydrates_per_100", "carbohydrates"),
                ("fat_per_100", "fat"),
            )
        }
        if values["calories_per_100"] is None:
            energy_kj = _number(nutriments.get("energy-kj_100ml"))
            if energy_kj is not None:
                values["calories_per_100"] = energy_kj / 4.184

    if any(value is None for value in values.values()):
        return None

    brands = str(product.get("brands") or "").strip()
    return {
        "id": f"off:{code}",
        "source": "OPEN_FOOD_FACTS",
        "source_id": code,
        "barcode": code,
        "name": name,
        "brand": brands or None,
        "category": "Open Food Facts",
        **values,
        "measurement_unit": unit,
        "basis": basis,
    }


def search_open_food_facts(query: str, limit: int = 30) -> list[dict[str, object]]:
    normalized = " ".join(query.casefold().split())
    if len(normalized) < 2:
        return []

    now = time.monotonic()
    with _CACHE_LOCK:
        cached = _CACHE.get(normalized)
        if cached and cached[0] > now:
            return cached[1][:limit]

    params = urlencode({
        "q": query.strip(),
        "langs": "it",
        "page": 1,
        "page_size": min(max(limit, 1), 50),
        "boost_phrase": "true",
        "fields": ",".join((
            "code", "product_name", "product_name_it", "generic_name",
            "generic_name_it", "brands", "nutriments", "countries_tags",
            "languages_tags", "lang", "categories_tags", "quantity", "ingredients_text",
            "ingredients_text_it", "product_type", "unique_scans_n",
        )),
    })
    request = Request(
        f"{_SEARCH_URL}?{params}",
        headers={"User-Agent": _USER_AGENT, "Accept": "application/json"},
        method="GET",
    )
    try:
        with urlopen(request, timeout=10) as response:
            payload = json.loads(response.read().decode("utf-8"))
    except Exception as exc:
        raise HTTPException(
            status_code=502,
            detail="Ricerca Open Food Facts temporaneamente non disponibile.",
        ) from exc

    hits = payload.get("hits", []) if isinstance(payload, dict) else []
    if isinstance(hits, dict):
        hits = hits.get("hits", [])
    results = []
    if isinstance(hits, list):
        for hit in hits:
            if not isinstance(hit, dict):
                continue
            food = normalize_product(hit)
            if food is not None:
                results.append(food)
            if len(results) >= limit:
                break

    results.sort(
        key=lambda item: (
            0 if item.get("name", "").casefold() == normalized else 1,
            0 if item.get("name", "").casefold().startswith(normalized) else 1,
        )
    )

    with _CACHE_LOCK:
        _CACHE[normalized] = (now + _CACHE_TTL_SECONDS, results)
        expired = [key for key, (expires, _) in _CACHE.items() if expires <= now]
        for key in expired:
            _CACHE.pop(key, None)
    return results[:limit]
