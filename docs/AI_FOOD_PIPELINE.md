# Morsi food recognition pipeline

## 0.5.8 Alpha: staged recognition, catalog matching and nutrition estimates

The photo workflow follows this order:

1. Analyze the image and identify the complete food, visible brand/variant, and whether it is a packaged commercial product, a prepared dish, or a single ingredient.
2. Run a second multimodal pass over the same photo and the local catalog snapshot. Gemini must return the exact candidate ID only when the photo supports that match. User-created foods have priority. A confirmed match reuses its local nutrition values and skips external lookup.
3. For foods without a local match, packaged products only proceed to Google Search grounding. The search call uses the dedicated `GEMINI_SEARCH_MODEL` (default `gemini-3.8-flash`); the visual/nutrition model remains `GEMINI_MODEL` (default `gemini-3.5-flash`). A result is not called web-verified unless Google grounding metadata and sources are returned. Generic prepared dishes do not trigger commercial web searches.
4. Search Open Food Facts using the verified commercial name and brand. Accept a catalog result only when the identity is consistent; a similar generic product is not proof of an exact match.
5. If no trustworthy catalog match exists, request an indicative per-100 g estimate for calories, protein, carbohydrate and fat. A dedicated second estimate pass runs if the visual response omitted any macro.
6. When the user confirms and saves a new manual food/diary entry, the food is stored in the local catalog so later photos can match it before external lookup.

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


## Deployment requirement

The Android app sends its local catalog snapshot to the API. This staged pipeline only runs when the connected Morsi API is also updated to `0.5.8-alpha.1`. If Settings reports an older server version (for example `0.4.2`), that running backend does not contain this pipeline and cannot perform the new catalog comparison or Google Search pass. Updating the GitHub branch alone does not update the running Docker service.
