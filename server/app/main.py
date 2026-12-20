"""Morsi self-hosted backend API, version 0.3."""

from fastapi import FastAPI, HTTPException
from sqlalchemy.exc import SQLAlchemyError

from app.database import check_database_connection, create_database_engine

app = FastAPI(
    title="Morsi API",
    description="Self-hosted API for the Morsi food diary and food catalog.",
    version="0.3.0",
)

_engine = None


@app.get("/api/v1/health", tags=["system"])
def health_check() -> dict[str, str]:
    """Liveness check: confirms that the API process is running."""
    return {"status": "ok", "service": "morsi-api", "version": app.version}


@app.get("/api/v1/health/ready", tags=["system"])
def readiness_check() -> dict[str, str]:
    """Readiness check: confirms that the API can reach PostgreSQL."""
    global _engine

    try:
        if _engine is None:
            _engine = create_database_engine()
        check_database_connection(_engine)
    except (RuntimeError, SQLAlchemyError, ValueError) as exc:
        raise HTTPException(
            status_code=503,
            detail="Database is not available",
        ) from exc

    return {"status": "ready", "database": "connected"}
