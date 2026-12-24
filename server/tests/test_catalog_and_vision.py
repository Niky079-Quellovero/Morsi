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
            "grams_per_piece": 12.5,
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
    assert parsed["foods"][0]["grams_per_piece"] == 12.5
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


def test_packaged_vision_result_is_enriched_with_catalog_matches(monkeypatch):
    from app import vision

    calls = []
    expected = [{"id": "off:123", "name": "Biscotti esempio", "calories_per_100": 480}]
    monkeypatch.setattr(vision, "search_open_food_facts", lambda query, limit: calls.append((query, limit)) or expected)
    payload = {
        "foods": [
            {"name": "Biscotti esempio", "brand": "Marca", "search_query": "Biscotti esempio", "identity_type": "packaged"},
            {"name": "Pasta al pomodoro", "identity_type": "dish"},
        ]
    }

    result = vision._enrich_packaged_foods(payload)

    assert calls == [("Marca Biscotti esempio Biscotti esempio", 8)]
    assert result["foods"][0]["catalog_matches"] == expected
    assert result["foods"][1]["catalog_matches"] == []


def test_gemini_uses_fallback_model_after_primary_404(monkeypatch):
    import io
    import urllib.error
    from app import vision

    calls = []

    def fake_generate(model, request_body, api_key):
        calls.append(model)
        if model == "primary-model":
            raise urllib.error.HTTPError(
                "https://example.invalid", 404, "Not Found", None, io.BytesIO(b'{"error":"not found"}')
            )
        return {"ok": True}

    monkeypatch.setenv("GEMINI_MODEL", "primary-model")
    monkeypatch.setenv("GEMINI_FALLBACK_MODEL", "fallback-model")
    monkeypatch.setattr(vision, "_generate_content", fake_generate)

    assert vision._call_gemini({}, "test-key") == {"ok": True}
    assert calls == ["primary-model", "fallback-model"]


def test_gemini_retries_temporary_503(monkeypatch):
    import io
    import urllib.error
    from app import vision

    calls = []

    def fake_generate(model, request_body, api_key):
        calls.append(model)
        if len(calls) == 1:
            raise urllib.error.HTTPError(
                "https://example.invalid", 503, "Unavailable", None, io.BytesIO(b'{"error":"busy"}')
            )
        return {"ok": True}

    monkeypatch.setenv("GEMINI_MODEL", "primary-model")
    monkeypatch.setenv("GEMINI_FALLBACK_MODEL", "fallback-model")
    monkeypatch.setattr(vision, "_generate_content", fake_generate)
    monkeypatch.setattr(vision.time, "sleep", lambda _: None)

    assert vision._call_gemini({}, "test-key") == {"ok": True}
    assert calls == ["primary-model", "primary-model"]



def test_local_catalog_matching_prioritizes_user_created_foods():
    from app.vision import LocalFoodCandidate, _match_local_catalog

    user_food = LocalFoodCandidate(
        id="user-1", name="Hamburger di pollo", category="Miei alimenti",
        calories_per_100=180, protein_per_100=18, carbohydrates_per_100=8,
        fat_per_100=8, is_user_created=True, data_source="USER"
    )
    cached_food = LocalFoodCandidate(
        id="off-1", name="Hamburger di pollo", category="Open Food Facts",
        calories_per_100=190, protein_per_100=17, carbohydrates_per_100=9,
        fat_per_100=9, is_user_created=False, data_source="OPEN_FOOD_FACTS"
    )

    result = _match_local_catalog(
        {"foods": [{"name": "Hamburger di pollo", "search_query": "hamburger di pollo"}]},
        [cached_food, user_food],
    )

    matches = result["foods"][0]["local_matches"]
    assert [match["id"] for match in matches[:2]] == ["user-1", "off-1"]


def test_grounded_product_lookup_uses_google_search(monkeypatch):
    from app import vision

    captured = {}
    def fake_call(request_body, api_key, preferred_model=None):
        captured.update(request_body)
        captured["preferred_model"] = preferred_model
        return {"candidates": [{"content": {"parts": [{"text": json.dumps({
            "matched_product": True,
            "name": "Nutella Biscuits",
            "brand": "Nutella",
            "search_query": "Nutella Biscuits",
            "nutrition_per_100g": None,
            "nutrition_note": "Valori non verificati."
        })}]}, "groundingMetadata": {"groundingChunks": [{"web": {"title": "Ferrero", "uri": "https://www.ferrero.com/"}}], "searchEntryPoint": {"renderedContent": "<div>Google Search</div>"}, "webSearchQueries": ["Nutella Biscuits"]}}]}

    monkeypatch.setattr(vision, "_call_gemini", fake_call)
    food = {"name": "Biscotto ripieno", "brand": "Nutella", "search_query": "Nutella Biscuit", "description": "Biscotto rotondo ripieno."}

    vision._search_packaged_product(food, "test-key")

    assert captured["tools"] == [{"google_search": {}}]
    assert captured["preferred_model"] == "gemini-3.8-flash"
    assert food["name"] == "Nutella Biscuits"
    assert food["web_lookup"] == "verified_product"
    assert food["web_search_entry_point"] == "<div>Google Search</div>"
    assert food["web_sources"][0]["title"] == "Ferrero"


def test_missing_nutrition_gets_a_second_estimation_pass(monkeypatch):
    from app import vision

    captured = {}
    def fake_call(request_body, api_key):
        captured.update(request_body)
        return {
            "candidates": [{"content": {"parts": [{"text": json.dumps({
                "foods": [{
                    "index": 0,
                    "nutrition_per_100g": {"kcal": 165, "protein_g": 4, "carbs_g": 22, "fat_g": 7},
                    "confidence": 0.42,
                    "note": "Stima indicativa."
                }]
            })}]}}]
        }

    monkeypatch.setattr(vision, "_call_gemini", fake_call)
    result = {"foods": [{"name": "Pasta al pomodoro", "nutrition_per_100g": None}]}

    vision._estimate_missing_nutrition(result, "test-key", image=b"fake-image")

    assert "inline_data" in captured["contents"][0]["parts"][0]

    assert result["foods"][0]["nutrition_per_100g"]["kcal"] == 165
    assert result["foods"][0]["nutrition_confidence"] == 0.42



def test_packaged_catalog_enrichment_rejects_unrelated_generic_matches(monkeypatch):
    from app import vision

    monkeypatch.setattr(vision, "search_open_food_facts", lambda query, limit: [
        {"id": "off:nutella", "name": "Nutella Biscuits", "brand": "Nutella"},
        {"id": "off:spread", "name": "Nutella crema spalmabile", "brand": "Nutella"},
        {"id": "off:generic", "name": "Biscotti al cacao", "brand": "Marca generica"},
    ])
    result = {"foods": [{
        "name": "Nutella Biscuits",
        "brand": "Nutella",
        "search_query": "Nutella Biscuits",
        "identity_type": "packaged",
    }]}

    vision._enrich_packaged_foods(result)

    assert [item["id"] for item in result["foods"][0]["catalog_matches"]] == ["off:nutella"]



def test_visual_catalog_resolution_uses_selected_user_food_and_local_nutrition(monkeypatch):
    from app import vision

    user_food = vision.LocalFoodCandidate(
        id="my-nutella-biscuit", name="Nutella Biscuit", brand="Nutella",
        category="Dolci", calories_per_100=510, protein_per_100=6,
        carbohydrates_per_100=66, fat_per_100=25, is_user_created=True,
        data_source="USER"
    )
    payload = vision.FoodVisionRequest(
        image_base64="eA==" * 60,
        local_catalog=[user_food]
    )
    monkeypatch.setattr(vision, "_call_gemini", lambda request, key: {
        "candidates": [{"content": {"parts": [{"text": json.dumps({
            "foods": [{
                "index": 0, "identity_type": "packaged", "product_name": "Nutella Biscuit",
                "brand": "Nutella", "search_query": "Nutella Biscuit",
                "candidate_id": "my-nutella-biscuit", "match_confidence": 0.96,
                "reason": "Confezione e forma corrispondono."
            }]
        })}]}}]
    })

    result = {"foods": [{
        "name": "Biscotto al cacao", "description": "Biscotto ripieno",
        "identity_type": "dish", "nutrition_per_100g": None,
        "local_matches": []
    }]}
    vision._refine_identity_and_match_catalog(result, b"image", payload, "test-key")

    food = result["foods"][0]
    assert food["name"] == "Nutella Biscuit"
    assert food["identity_type"] == "packaged"
    assert food["local_matches"][0]["id"] == "my-nutella-biscuit"
    assert food["nutrition_per_100g"]["kcal"] == 510
    assert food["nutrition_source"] == "local_catalog"


def test_grounded_product_lookup_requires_real_grounding_metadata(monkeypatch):
    from app import vision

    monkeypatch.setattr(vision, "_call_gemini", lambda request, key, preferred_model=None: {
        "candidates": [{"content": {"parts": [{"text": json.dumps({
            "matched_product": True, "name": "Nutella Biscuits", "brand": "Nutella"
        })}]}}]
    })
    food = {"name": "Biscotto ripieno", "brand": "Nutella", "search_query": "Nutella Biscuit"}

    vision._search_packaged_product(food, "test-key")

    assert food["web_lookup"] == "search_not_performed"
    assert "web_sources" not in food



def test_grounded_json_parser_accepts_fenced_json():
    from app.vision import _parse_json_text

    assert _parse_json_text('```json\\n{"matched_product": true}\\n```') == {"matched_product": True}


def test_open_food_facts_lookup_is_skipped_for_confirmed_local_match(monkeypatch):
    from app import vision

    calls = []
    monkeypatch.setattr(vision, "search_open_food_facts", lambda query, limit: calls.append(query) or [])
    result = {"foods": [{
        "name": "Hamburger di pollo",
        "identity_type": "packaged",
        "local_catalog_match": True,
        "catalog_matches": []
    }]}

    vision._enrich_packaged_foods(result)

    assert calls == []


def test_vision_parser_tolerates_null_or_malformed_food_and_ingredient_lists():
    from app.vision import _parse_food_result

    parsed = _parse_food_result(json.dumps({
        "dish_name": "Piatto",
        "foods": [
            {"name": "Pasta", "ingredients": None},
            {"name": "Riso", "ingredients": "not-a-list"},
        ],
    }))

    assert [food["name"] for food in parsed["foods"]] == ["Pasta", "Riso"]
    assert parsed["foods"][0]["ingredients"] == []
    assert parsed["foods"][1]["ingredients"] == []


def test_vision_parser_tolerates_non_list_foods():
    from app.vision import _parse_food_result

    parsed = _parse_food_result(json.dumps({"dish_name": "Piatto", "foods": None}))

    assert parsed["foods"] == []




def test_local_catalog_candidate_preserves_grounded_grams_per_piece():
    from app.vision import LocalFoodCandidate, _candidate_payload

    candidate = LocalFoodCandidate(
        id="piece-food",
        name="Biscotto",
        calories_per_100=480,
        protein_per_100=6,
        carbohydrates_per_100=68,
        fat_per_100=20,
        grams_per_piece=12.5,
    )

    assert _candidate_payload(candidate)["grams_per_piece"] == 12.5


def test_photo_analysis_skips_visual_catalog_pass_without_local_catalog(monkeypatch):
    from app import vision

    monkeypatch.setenv("GEMINI_API_KEY", "test-key")
    monkeypatch.setattr(vision, "_decode_image", lambda payload: b"image")
    monkeypatch.setattr(vision, "_call_gemini", lambda request, key: {
        "candidates": [{
            "content": {"parts": [{"text": json.dumps({
                "dish_name": "Pasta",
                "foods": [{
                    "name": "Pasta al pomodoro",
                    "confidence": 0.9,
                    "description": "Pasta con pomodoro",
                    "identity_type": "dish",
                    "nutrition_per_100g": {
                        "kcal": 150, "protein_g": 5, "carbs_g": 25, "fat_g": 3
                    },
                    "nutrition_confidence": 0.8,
                    "ingredients": []
                }]
            })}]}
        }]
    })
    refine_calls = []
    monkeypatch.setattr(
        vision,
        "_refine_identity_and_match_catalog",
        lambda *args: refine_calls.append(True) or args[0],
    )
    monkeypatch.setattr(vision, "_enrich_packaged_foods", lambda result: result)

    result = vision.analyze_food_photo(
        vision.FoodVisionRequest(image_base64="eA==" * 60)
    )

    assert result["foods"][0]["name"] == "Pasta al pomodoro"
    assert refine_calls == []
