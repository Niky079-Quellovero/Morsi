# Morsi 0.5.8-alpha.1 (Alfa)

Morsi 0.5 adds Open Food Facts-backed catalog search with Italian-language preference, composite-dish photo recognition, and a user-selectable accent palette. The Android diary remains offline-first: Room is still the source of truth for diary entries until the sync API is implemented.

## Included

- Android app version `0.5.8-alpha.1` (versionCode `11`).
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
- Gemini-powered food photo analysis through the self-hosted API, available without creating or signing into a Morsi account. The app sends a photo to the Morsi server, which forwards it to Google Gemini; Morsi does not persist the image. Results include indicative nutrition estimates per 100 g when the model can provide them, with uncertainty notes. Portion weight is never inferred from the photo.
- Search endpoint `GET /api/v1/foods/search?q=...` queries Open Food Facts Search-a-licious, preferring Italian-language product names and products tagged as available in Italy. The API returns normalized barcode, brand, and per-100 g / per-100 ml nutrition data; Android caches selected search results in Room.
- Legacy USDA catalog records are hidden from the selectable food catalog; existing diary and recipe data are preserved. Open Food Facts data are attributed and remain subject to the ODbL.

## Configure the HP server

Keep the existing `server/.env` and its current `POSTGRES_PASSWORD`. Do not replace the database password for an existing PostgreSQL volume.

Add a JWT signing secret and a Gemini API key to the existing `.env`:

```bash
openssl rand -hex 32
nano .env
```

Add the generated value as:

```dotenv
MORSI_JWT_SECRET=paste-the-generated-random-value-here
GEMINI_API_KEY=paste-your-Google-AI-Studio-key-here
GEMINI_MODEL=gemini-3.5-flash
GEMINI_FALLBACK_MODEL=gemini-3.8-flash
GEMINI_SEARCH_MODEL=gemini-3.8-flash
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

## Food catalog

The public catalog endpoint searches Open Food Facts in real time. It does not bulk-download or mirror the full database. Search prefers Italian-language product names and keeps products tagged for Italy as well as common foods with an explicit Italian name, even when their country tag reflects their origin. The Android client caches results selected from search locally in Room.

Open Food Facts is distributed under the Open Database License (ODbL). Morsi attributes the source and does not redistribute a bulk copy of the database. See [Open Food Facts](https://world.openfoodfacts.org/) for database and attribution details.

## Configure food photo AI (0.5.8)

The API retries transient 429/503 and connection errors once, then tries a configured fallback model. The default fallback and dedicated Google Search grounding model are `gemini-3.8-flash`. The primary visual/nutrition model remains `gemini-3.5-flash`. Check the safe diagnostics endpoint `GET /api/v1/vision/status` to verify the configured model IDs; it never exposes credentials. Packaged-food suggestions are enriched with matching Open Food Facts records when available. A match is a catalog candidate, not an automatic confirmation.



1. Create a Gemini API key in [Google AI Studio](https://aistudio.google.com/apikey).
2. Add the key to the existing server `.env` as `GEMINI_API_KEY=...`; keep it private and never commit it. The default model is `gemini-3.5-flash`; override with `GEMINI_MODEL` if needed.
3. Rebuild only the API service with `docker compose up -d --build api`.

The endpoint `POST /api/v1/vision/analyze` accepts JPEG/PNG/WebP images up to 6 MB and does not require a Morsi bearer token. It does not persist images. The Android app still needs a configured HTTPS server, but signing into a Morsi account is not required for photo analysis.

## Important boundaries in 0.5.5

- Account creation and login are implemented, but diary, recipes, preferences, and device data are **not synchronized yet**. The account is reserved for future synchronization.
- The Android app keeps the access token encrypted on the device, but does not yet use it for diary upload/download.
- Access tokens expire after one hour. Refresh-token rotation, email verification, password reset, and account deletion are not implemented yet.
- The account API should be treated as an initial self-hosted implementation, not a fully audited production identity service.
- Photo analysis requires `GEMINI_API_KEY` in the server's private `.env`. It uses the Gemini Developer API within the project's configured quota. Free-tier availability and limits are controlled by Google and are not guaranteed. On the free tier, Google may use submitted content to improve its products. Do not send photos containing faces, private documents, or other sensitive material. Morsi forwards the image transiently and does not save it.
- AI may return indicative average nutrition values per 100 g for recognizable foods and generic dishes. These are estimates, not verified package-label data. Branded products should be checked against a reliable catalog or label. The app never estimates the photographed portion's weight; quantity remains a manual input.
- When a user confirms a new manual food, Morsi saves it to the local catalog by default. The optional favorite star is separate from catalog saving.
- Open Food Facts is queried live through its public API. Morsi attributes the source and does not redistribute a bulk copy of the database. CREA is not currently integrated.

## Data sources and attribution

- Open Food Facts: https://world.openfoodfacts.org/ — ODbL database. Product data are searched live and attributed; Morsi does not redistribute a bulk copy.
- CREA food-composition tables: https://www.crea.gov.it/-/Tabella-Di-Composizione-Degli-Alimenti — consulted as a source; not scraped or redistributed by this importer.

## Database safety

- The PostgreSQL named volume is `morsi_postgres_data`.
- `docker compose down` preserves it.
- Never use `docker compose down -v` unless you deliberately want to delete the database.
- This version uses SQLAlchemy `create_all` for the first schema. A formal Alembic migration workflow is still needed before future schema changes.

## Recover an existing Morsi account

If the login rejects a password you believe is correct, do not delete the PostgreSQL volume or recreate the account database. First confirm that you are using the same email address used at registration. If the password still fails, reset only that account's password interactively:

```bash
cd server
docker compose up -d --build api
docker compose exec api python scripts/reset_account_password.py account@example.com
```

The script asks for the new password twice without displaying it, updates only the matching user's password hash, and leaves diary data and the PostgreSQL volume untouched. Replace the example email with the exact email used for the Morsi account. Never share the password or commit it to the repository.
