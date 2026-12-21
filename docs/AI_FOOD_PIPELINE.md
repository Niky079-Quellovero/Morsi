# Morsi food recognition pipeline

This document records the staged architecture for photo-assisted food entry.

## 0.5.5 Alfa: structured recognition and nutrition estimates

The vision response now separates:
- `name`: the visible food or complete dish, kept as one diary item;
- `identity_type`: `packaged`, `dish`, or `ingredient`;
- `brand` and `search_query`: optional identity hints for a future lookup stage;
- `nutrition_per_100g`: four values (kcal, protein, carbohydrate, fat) when the model can provide a defensible estimate;
- `nutrition_confidence` and `nutrition_note`: explicit uncertainty metadata;
- `ingredients`: optional nested ingredients for later recipe creation.

Generic dishes may receive approximate nutrition per 100 g. A branded packaged product must not be assigned fabricated exact label values from an unclear photo. Missing nutrition stays null and the user can enter values manually.

Selecting an AI suggestion opens the manual food editor with any returned values prefilled. Saving a new manual entry always creates a local catalog item; the optional star marks it as a favorite. The diary entry links to that catalog item.

## Planned 0.6: lookup before estimation

The next stage can use the structured identity hints as a lookup pipeline:

1. Ask vision to identify the complete food and classify packaged product versus prepared dish.
2. For packaged products, search the local catalog and external food sources using the product name, brand, and search query.
3. Accept an external match only when identity evidence is strong enough; prefer barcode or exact brand/product matches over loose text similarity.
4. If a trustworthy match exists, return its stored per-100 g nutrition and source attribution.
5. If no trustworthy match exists, use a clearly labelled estimate where appropriate or leave values editable.
6. Save a confirmed new food to the local catalog by default; the favorite star remains optional.

For prepared dishes such as pasta with tomato, preserve the complete dish name and use recipe/dish matching rather than treating the plate as a branded packaged product.

## Safety and data quality

- A photo does not reveal the eaten weight or portion size reliably. The user enters quantity.
- AI estimates are not equivalent to package-label data.
- Never silently replace a confirmed user/catalog item with a lower-confidence model guess.
- Keep source and confidence visible so users can distinguish verified catalog values from estimates.
- Do not persist the original image as part of this pipeline.
