# Morsi 0.4.2

Morsi 0.4 adds the first account service, the first server-side food catalog, and local day/month/year statistics. The Android diary remains offline-first: Room is still the source of truth for diary entries until the sync API is implemented.

## Included

- Android app version `0.4`.
- Server URL and API/PostgreSQL readiness check in Settings.
- Account registration and login with Argon2id password hashing and one-hour JWT access tokens.
- Android access-token storage using AndroidX EncryptedSharedPreferences.
- Auth endpoints:
  - `POST /api/v1/auth/register`
  - `POST /api/v1/auth/login`
  - `GET /api/v1/auth/me` (Bearer token required)
- Initial SQLAlchemy tables are created automatically when the API starts with a working database.
- Local statistics for the last 7 days, 12 months, or 5 years. These are computed from Room data and do not yet sync to the server.
- Mutually exclusive metric or US customary display units. Nutrition values remain normalized per 100 g/ml, with unit conversions handled locally.
- Gemini-powered food photo analysis through the self-hosted API. The app sends a photo to the Morsi server, which forwards it to Google Gemini; Morsi does not persist the image. Results are suggestions only and must be checked against the food catalog. The model does not estimate grams or nutritional values.
- USDA FoodData Central importer for Foundation Foods and SR Legacy, plus a searchable server endpoint `GET /api/v1/foods/search?q=...`. Android catalog searches query the server and cache returned USDA entries in Room when a server URL is configured.
- USDA data are public domain under CC0 1.0; the catalog preserves USDA source identifiers and source labels.

## Configure the HP server

Keep the existing `server/.env` and its current `POSTGRES_PASSWORD`. Do not replace the database password for an existing PostgreSQL volume.

Add a JWT signing secret and a Gemini API key to the existing `.env`:

```bash
openssl rand -hex 32
nano .env
```

Add the generated value as:

```dotenv
MORSI_JWT_SECRET=paste-the-generated-random-value-here\nGEMINI_API_KEY=paste-your-Google-AI-Studio-key-here\nGEMINI_MODEL=gemini-2.5-flash-lite
```

Never commit `.env`, the generated secret, or database credentials.

Build and start from the `server` directory:

```bash
docker compose up -d --build
docker compose ps
curl http://127.0.0.1:8085/api/v1/health
curl http://127.0.0.1:8085/api/v1/health/ready
```

The Compose host binding is `127.0.0.1:8085` to container port `8000`, matching the current Cloudflare Tunnel route. PostgreSQL remains private inside the Compose network. Do not expose its port.

## Import the initial USDA catalog

After rebuilding the API image:

```bash
docker compose exec api python -m scripts.import_usda
```

The importer downloads the USDA Foundation Foods and SR Legacy CSV archives directly from FoodData Central, then imports foods with energy, protein, carbohydrate, and total-fat values. The archives are not stored in Git. The operation can take a few minutes depending on the server connection.

To import only one dataset:

```bash
docker compose exec api python -m scripts.import_usda --datasets foundation
docker compose exec api python -m scripts.import_usda --datasets sr_legacy
```

The API search endpoint is public because it only exposes the public catalog. It returns up to 50 results per request.

## Configure food photo AI\n\n1. Create a Gemini API key in [Google AI Studio](https://aistudio.google.com/apikey).\n2. Add the key to the existing server `.env` as `GEMINI_API_KEY=...`; keep it private and never commit it. The default model is `gemini-2.5-flash-lite`; override with `GEMINI_MODEL` if needed.\n3. Rebuild only the API service with `docker compose up -d --build api`.\n\nThe endpoint `POST /api/v1/vision/analyze` requires a valid Morsi bearer token, accepts JPEG/PNG/WebP images up to 6 MB, and does not persist images. The Android app requires an active account session and a configured HTTPS server.\n\n## Important boundaries in 0.4.2

- Account creation and login are implemented, but diary, recipes, preferences, and device data are **not synchronized yet**.
- The Android app keeps the access token encrypted on the device, but does not yet use it for diary upload/download.
- Access tokens expire after one hour. Refresh-token rotation, email verification, password reset, and account deletion are not implemented yet.
- The account API should be treated as an initial self-hosted implementation, not a fully audited production identity service.
- Photo analysis requires `GEMINI_API_KEY` in the server's private `.env`. It uses the Gemini Developer API free tier when the Google project is eligible and within quota; free-tier availability and limits are controlled by Google and are not guaranteed. On the free tier, Google may use submitted content to improve its products. Do not send photos containing faces, private documents, or other sensitive material. Morsi forwards the image transiently and does not save it.\n- Photo analysis identifies visible foods only. It never invents grams, portions, calories, or macros. The user must confirm the food and choose the matching catalog entry; quantity remains a manual input.
- Open Food Facts is not bulk-merged into this catalog yet: its ODbL share-alike conditions require a separate licensing and database-distribution decision. CREA tables are accessible online, but their reuse terms and a reliable bulk export need verification before importing them.
- No nutritional value is inferred by the photo feature or invented by the app. Imported values retain their source identifiers.

## Data sources and attribution

- USDA FoodData Central: https://fdc.nal.usda.gov/ — public-domain CC0 1.0 data. Suggested attribution: U.S. Department of Agriculture, Agricultural Research Service, FoodData Central.
- CREA food-composition tables: https://www.crea.gov.it/-/Tabella-Di-Composizione-Degli-Alimenti — consulted as a source; not scraped or redistributed by this importer.
- Open Food Facts: https://world.openfoodfacts.org/ — ODbL database with attribution and share-alike obligations; integration is deferred until the distribution model is decided.

## Database safety

- The PostgreSQL named volume is `morsi_postgres_data`.
- `docker compose down` preserves it.
- Never use `docker compose down -v` unless you deliberately want to delete the database.
- This version uses SQLAlchemy `create_all` for the first schema. A formal Alembic migration workflow is still needed before future schema changes.
