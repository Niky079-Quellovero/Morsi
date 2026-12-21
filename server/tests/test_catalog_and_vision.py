"""Regression tests for catalog relevance and composite food vision output."""
import json

from sqlalchemy import create_engine
from sqlalchemy.orm import Session

from app import main
from app.models import Base, FoodCatalogItem
from app.vision import _parse_food_result


def test_catalog_search_hides_pediatric_food_and_ranks_exact_match():
    engine = create_engine("sqlite+pysqlite://")
    Base.metadata.create_all(bind=engine)
    with Session(engine) as db:
        db.add_all([
            FoodCatalogItem(id="baby", source="USDA", source_id="1", name="Baby food, banana puree", brand=None, calories_per_100=50, protein_per_100=1, carbohydrates_per_100=12, fat_per_100=0),
            FoodCatalogItem(id="banana_sliced", source="USDA", source_id="2", name="Bananas, raw, sliced", brand=None, calories_per_100=89, protein_per_100=1.1, carbohydrates_per_100=22.8, fat_per_100=0.3),
            FoodCatalogItem(id="banana", source="USDA", source_id="3", name="Banana", brand=None, calories_per_100=89, protein_per_100=1.1, carbohydrates_per_100=22.8, fat_per_100=0.3),
        ])
        db.commit()
        results = main.search_foods(q="banana", limit=10, db=db)

    assert [item["id"] for item in results] == ["banana", "banana_sliced"]
    engine.dispose()


def test_vision_parser_keeps_composite_dish_and_nested_ingredients():
    raw = {
        "dish_name": "Biscotto ripieno",
        "foods": [{
            "name": "Biscotto ripieno alla crema di cacao",
            "confidence": 0.96,
            "description": "Biscotto farcito.",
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
