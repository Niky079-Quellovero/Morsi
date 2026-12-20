"""Import USDA FoodData Central Foundation and SR Legacy CSV archives.

The archives are downloaded on demand and are not committed to the repository.
USDA FoodData Central data are public domain (CC0 1.0); keep the source field
and attribution when redistributing the resulting catalog.
"""
from __future__ import annotations

import argparse
import csv
import io
import urllib.request
import zipfile
from collections import defaultdict

from sqlalchemy.dialects.postgresql import insert

from app.database import get_engine
from app.models import Base, FoodCatalogItem

DATASETS = {
    "foundation": "https://fdc.nal.usda.gov/fdc-datasets/FoodData_Central_foundation_food_csv_2026-10-29.zip",
    "sr_legacy": "https://fdc.nal.usda.gov/fdc-datasets/FoodData_Central_sr_legacy_food_csv_2018-04.zip",
}
NUTRIENTS = {"1008": "calories_per_100", "1003": "protein_per_100", "1005": "carbohydrates_per_100", "1004": "fat_per_100"}


def read_csv(archive: zipfile.ZipFile, suffix: str):
    matches = [name for name in archive.namelist() if name.lower().endswith(suffix.lower().lstrip("/"))]
    if not matches:
        raise RuntimeError(f"CSV file ending in {suffix} not found in USDA archive")
    with archive.open(matches[0]) as stream:
        text = io.TextIOWrapper(stream, encoding="utf-8-sig", newline="")
        yield from csv.DictReader(text)


def import_dataset(name: str, url: str) -> int:
    print(f"Downloading USDA {name} dataset…", flush=True)
    request = urllib.request.Request(url, headers={"User-Agent": "Morsi/0.4 (self-hosted food catalog)"})
    with urllib.request.urlopen(request, timeout=90) as response:
        payload = response.read()
    with zipfile.ZipFile(io.BytesIO(payload)) as archive:
        foods = {}
        for row in read_csv(archive, "/food.csv"):
            fdc_id = row.get("fdc_id")
            description = (row.get("description") or "").strip()
            if fdc_id and description:
                foods[fdc_id] = description

        nutrients = defaultdict(dict)
        for row in read_csv(archive, "/food_nutrient.csv"):
            fdc_id = row.get("fdc_id")
            nutrient_id = row.get("nutrient_id")
            target = NUTRIENTS.get(str(nutrient_id))
            amount = row.get("amount")
            if fdc_id in foods and target and amount not in (None, ""):
                try:
                    nutrients[fdc_id][target] = float(amount)
                except ValueError:
                    pass

    records = []
    for fdc_id, name_value in foods.items():
        values = nutrients.get(fdc_id, {})
        if not all(key in values for key in NUTRIENTS.values()):
            continue
        records.append({
            "id": f"usda:{fdc_id}",
            "source": "USDA",
            "source_id": str(fdc_id),
            "name": name_value,
            "brand": None,
            **values,
        })

    if records:
        engine = get_engine()
        with engine.begin() as connection:
            for offset in range(0, len(records), 500):
                batch = records[offset:offset + 500]
                statement = insert(FoodCatalogItem).values(batch)
                statement = statement.on_conflict_do_update(
                    index_elements=[FoodCatalogItem.id],
                    set_={
                        "name": statement.excluded.name,
                        "calories_per_100": statement.excluded.calories_per_100,
                        "protein_per_100": statement.excluded.protein_per_100,
                        "carbohydrates_per_100": statement.excluded.carbohydrates_per_100,
                        "fat_per_100": statement.excluded.fat_per_100,
                    },
                )
                connection.execute(statement)
    print(f"Imported/updated {len(records)} foods from USDA {name}.", flush=True)
    return len(records)


def main() -> None:
    parser = argparse.ArgumentParser(description="Import public-domain USDA FoodData Central foods.")
    parser.add_argument("--datasets", nargs="+", choices=DATASETS.keys(), default=["foundation", "sr_legacy"])
    args = parser.parse_args()
    Base.metadata.create_all(bind=get_engine())
    total = sum(import_dataset(dataset, DATASETS[dataset]) for dataset in args.datasets)
    print(f"Finished. Total imported/updated rows: {total}")


if __name__ == "__main__":
    main()
