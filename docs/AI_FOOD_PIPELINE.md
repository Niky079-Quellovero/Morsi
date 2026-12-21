# Morsi food recognition pipeline

## 0.5.8 Alfa: staged recognition, catalog matching and nutrition estimates

The photo workflow follows this order:

1. Analyze the image and identify the complete food, its visible brand/variant where possible, and whether it is a packaged commercial product, a prepared dish, or a single ingredient.
2. Compare the identified food with the device's local catalog first. User-created foods are ranked ahead of other locally cached catalog entries. A likely match is presented for confirmation; a match is never silently substituted.
3. For packaged products only, use Gemini with Google Search grounding to verify the exact commercial identity and variant. Generic prepared dishes such as pasta with tomato or a homemade chicken burger do not trigger commercial web searches.
4. Search Open Food Facts using the verified commercial name and brand. Accept a catalog result only when the identity is consistent; a similar generic product is not proof of an exact match.
5. If no trustworthy catalog match exists, keep the recognized food name and provide an indicative per-100 g estimate for calories, protein, carbohydrate and fat. Estimates must include confidence and a note describing assumptions.
6. When the user saves the new manual food/diary entry, the food is stored in the local catalog so later photos can match it before external lookup.

The API receives only a compact snapshot of the local food catalog (up to 250 entries) for matching. It does not upload diary history or account credentials.

## Result fields

- `name`: the visible food or complete dish, kept as one diary item;
- `identity_type`: `packaged`, `dish`, or `ingredient`;
- `brand` and `search_query`: commercial identity hints;
- `local_matches`: possible matches from the local catalog, with source and match confidence;
- `catalog_matches`: external Open Food Facts candidates for packaged products;
- `nutrition_per_100g`: indicative or externally verified values for kcal, protein, carbohydrate and fat;
- `nutrition_confidence` and `nutrition_note`: explicit uncertainty metadata;
- `ingredients`: optional nested ingredients for recipe creation.

## Data quality and privacy

- A photo does not reveal the eaten weight or portion size reliably. The user enters quantity.
- AI estimates are not equivalent to package-label data.
- Never silently replace a confirmed user/catalog item with a lower-confidence model guess.
- Keep source and confidence visible so users can distinguish catalog values from estimates.
- Do not persist the original image as part of this pipeline.
- Web grounding is used only for likely packaged products. Google Search availability and model support remain dependent on the configured Gemini model and API project.
