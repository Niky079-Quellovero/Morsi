# Morsi backend (0.3)

Initial self-hosted backend for Morsi, built with FastAPI and PostgreSQL.

## Current scope

- FastAPI application with API version prefix `/api/v1`.
- PostgreSQL service managed by Docker Compose.
- Liveness endpoint: `GET /api/v1/health`.
- Readiness endpoint: `GET /api/v1/health/ready` (checks PostgreSQL).
- PostgreSQL data stored in the named Docker volume `morsi_postgres_data`.

This is the backend foundation only. Diary, food catalog, authentication and Android synchronization endpoints will be added in subsequent steps.

## Start locally

From this directory:

1. Copy `.env.example` to `.env`.
2. Change `POSTGRES_PASSWORD` in `.env` to a strong private value.
3. Start the stack:

   ```bash
   docker compose up -d --build
   ```

4. Check the API:

   ```bash
   curl http://127.0.0.1:8000/api/v1/health
   curl http://127.0.0.1:8000/api/v1/health/ready
   ```

5. Open the interactive API documentation at `http://127.0.0.1:8000/docs`.

Stop the stack with `docker compose down`. The named PostgreSQL volume is preserved. To permanently delete the database volume, Docker Compose supports `docker compose down -v`; do not use that command unless you intentionally want to erase the database.

## Security notes

- Never commit the real `.env` file or production credentials.
- PostgreSQL is not published on a host port; it is reachable only inside the Compose network.
- The API is bound to host localhost (127.0.0.1) by default. Keep it that way until authentication, HTTPS and a secure remote-access path are configured.
- The initial health endpoints are intentionally unauthenticated and must not be treated as a production-ready public API.

## Planned next steps

1. Add database models and migrations.
2. Add authenticated users/devices and sync protocol.
3. Add food catalog and diary endpoints.
4. Connect Android repositories and WorkManager-based offline synchronization.
5. Add backup and restore procedures.
