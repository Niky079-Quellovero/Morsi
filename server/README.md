# Morsi 0.3

Morsi 0.3 begins the move from a phone-only data store to a self-hosted architecture. The Android app continues to use Room locally; this backend establishes the private API and PostgreSQL service that later synchronization features will use.

## Included in this version

- Android app version set to `0.3`.
- Android Settings includes a persistent HTTPS server URL and a live check against `/api/v1/health`.
- The Android connection check does not sync diary data yet; Room remains the active local source of truth until authenticated sync endpoints are implemented.
- FastAPI backend, exposed internally under `/api/v1`.
- PostgreSQL 17 managed by Docker Compose.
- Persistent named volume: `morsi_postgres_data`.
- Liveness endpoint: `GET /api/v1/health`.
- Readiness endpoint: `GET /api/v1/health/ready`, which checks the PostgreSQL connection.
- Container health checks and a non-root API container.
- Database connection built from separate environment values, so passwords containing URL-special characters are handled correctly.

## Start on the HP server

Run these commands from the `server` directory:

1. Create the private environment file:

   ```bash
   cp .env.example .env
   nano .env
   ```

2. Replace `POSTGRES_PASSWORD` with a long private password. Never commit `.env`.

3. Build and start the services:

   ```bash
   docker compose up -d --build
   ```

4. Check service status and API responses:

   ```bash
   docker compose ps
   curl http://127.0.0.1:8000/api/v1/health
   curl http://127.0.0.1:8000/api/v1/health/ready
   ```

5. Open the interactive API documentation locally at `http://127.0.0.1:8000/docs`.

Stop the services with `docker compose down`. The named PostgreSQL volume is preserved. Do not use `docker compose down -v` unless you intentionally want to erase the database.

## Security boundaries

- PostgreSQL is not published on a host port; it is accessible only inside the Compose network.
- The API is bound to host localhost (`127.0.0.1`). Keep it private until authentication, HTTPS and secure remote access are configured.
- The health endpoints are intentionally unauthenticated and reveal only service status.
- This is an initial backend foundation, not yet a production-ready sync service. Do not expose port 8000 publicly.

## Next implementation work

1. Add SQLAlchemy data models and database migrations.
2. Add user/device authentication and authorization before transmitting personal diary data.
3. Define versioned food, recipe and diary endpoints.
4. Implement change tracking, conflict handling and Android offline synchronization with WorkManager.
5. Add food data imports (including Open Food Facts and suitable Italian nutrition sources).
6. Configure encrypted remote access from the phone and automated database backups.
