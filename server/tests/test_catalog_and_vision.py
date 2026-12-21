"""Regression tests for Open Food Facts catalog normalization and composite food vision output."""
import json

from app.vision import _parse_food_result


def test_vision_parser_keeps_composite_dish_and_nested_ingredients():
    raw = {
        "dish_name": "Biscotto ripieno",
        "foods": [{
            "name": "Biscotto ripieno alla crema di cacao",
            "confidence": 0.96,
            "description": "Biscotto farcito.",
            "identity_type": "packaged",
            "brand": "Marca esempio",
            "search_query": "Marca esempio biscotto ripieno",
            "nutrition_per_100g": {
                "kcal": 480,
                "protein_g": 6.2,
                "carbs_g": 67.0,
                "fat_g": 21.0
            },
            "nutrition_confidence": 0.72,
            "nutrition_note": "Stima indicativa da verificare.",
            "ingredients": [
                {"name": "biscotto", "confidence": 0.99, "description": ""},
                {"name": "crema di cacao", "confidence": 0.92, "description": ""},
            ],
        }],
        "message": "",
    }

    parsed = _parse_food_result(json.dumps(raw))

    assert len(parsed["foods"]) == 1
    assert parsed["foods"][0]["name"] == "Biscotto ripieno alla crema di cacao"
    assert parsed["foods"][0]["identity_type"] == "packaged"
    assert parsed["foods"][0]["brand"] == "Marca esempio"
    assert parsed["foods"][0]["nutrition_per_100g"]["kcal"] == 480
    assert parsed["foods"][0]["nutrition_confidence"] == 0.72
    assert parsed["foods"][0]["nutrition_note"] == "Stima indicativa da verificare."
    assert [item["name"] for item in parsed["foods"][0]["ingredients"]] == ["biscotto", "crema di cacao"]



def test_open_food_facts_normalizes_italian_product_and_nutrients():
    from app.open_food_facts import normalize_product

    product = normalize_product({
        "code": "8000500037560",
        "product_name": "Crema spalmabile",
        "product_name_it": "Crema spalmabile italiana",
        "brands": "Marca",
        "countries_tags": ["en:italy"],
        "nutriments": {
            "energy-kcal_100g": 540,
            "proteins_100g": 6.5,
            "carbohydrates_100g": 57.5,
            "fat_100g": 30.9,
        },
    })

    assert product is not None
    assert product["id"] == "off:8000500037560"
    assert product["name"] == "Crema spalmabile italiana"
    assert product["source"] == "OPEN_FOOD_FACTS"
    assert product["measurement_unit"] == "G"
    assert product["calories_per_100"] == 540


def test_open_food_facts_rejects_non_italian_and_incomplete_products():
    from app.open_food_facts import normalize_product

    foreign = {
        "code": "1",
        "product_name": "Food",
        "countries_tags": ["en:france"],
        "nutriments": {
            "energy-kcal_100g": 100,
            "proteins_100g": 2,
            "carbohydrates_100g": 3,
            "fat_100g": 4,
        },
    }
    incomplete = {
        "code": "2",
        "product_name": "Food",
        "countries_tags": ["en:italy"],
        "nutriments": {"energy-kcal_100g": 100},
    }

    assert normalize_product(foreign) is None
    assert normalize_product(incomplete) is None



def test_open_food_facts_keeps_italian_name_even_without_italy_country_tag():
    from app.open_food_facts import normalize_product

    product = normalize_product({
        "code": "fresh-banana",
        "product_name": "Banana",
        "product_name_it": "Banana",
        "countries_tags": ["en:ecuador"],
        "nutriments": {
            "energy-kcal_100g": 89,
            "proteins_100g": 1.1,
            "carbohydrates_100g": 22.8,
            "fat_100g": 0.3,
        },
    })

    assert product is not None
    assert product["name"] == "Banana"
    assert product["id"] == "off:fresh-banana"


def test_food_search_endpoint_uses_open_food_facts(monkeypatch):
    from app import main

    expected = [{"id": "off:1", "name": "Banana"}]
    monkeypatch.setattr(main, "search_open_food_facts", lambda query, limit: expected)

    result = main.search_foods(q="banana", limit=10)

    assert result == expected



def test_open_food_facts_accepts_explicit_italian_language_tag():
    from app.open_food_facts import normalize_product

    product = normalize_product({
        "code": "it-banana",
        "product_name": "Banana",
        "lang": "it",
        "countries_tags": ["en:ecuador"],
        "nutriments": {
            "energy-kcal_100g": 89,
            "proteins_100g": 1.1,
            "carbohydrates_100g": 22.8,
            "fat_100g": 0.3,
        },
    })

    assert product is not None
    assert product["name"] == "Banana"


def test_open_food_facts_uses_legacy_search_when_search_alicious_has_no_matches(monkeypatch):
    from app import open_food_facts

    product = {
        "code": "8000000000001",
        "product_name": "Biscotti al cacao",
        "product_name_it": "Biscotti al cacao",
        "countries_tags": ["en:italy"],
        "nutriments": {
            "energy-kcal_100g": 480,
            "proteins_100g": 6,
            "carbohydrates_100g": 68,
            "fat_100g": 20,
        },
    }
    monkeypatch.setattr(open_food_facts, "_read_search_alicious", lambda query, limit: [])
    monkeypatch.setattr(open_food_facts, "_read_legacy_search", lambda query, limit: [product])
    open_food_facts._CACHE.clear()

    results = open_food_facts.search_open_food_facts("biscotti", 10)

    assert len(results) == 1
    assert results[0]["name"] == "Biscotti al cacao"
    assert results[0]["source"] == "OPEN_FOOD_FACTS"
