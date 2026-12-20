"""Morsi self-hosted backend API, version 0.4."""
from fastapi import FastAPI, HTTPException
from sqlalchemy.exc import SQLAlchemyError

from app.auth import router as auth_router
from app.database import check_database_connection, get_engine, initialize_database

app = FastAPI(
    title="Morsi API",
    description="Self-hosted API for the Morsi food diary and food catalog.",
    version="0.4.0",
)

app.include_router(auth_router)


@app.on_event("startup")
def startup() -> None:
    """Create the initial SQLAlchemy schema for a fresh installation."""
    initialize_database()


@app.get("/api/v1/health", tags=["system"])
def health_check() -> dict[str, str]:
    return {"status": "ok", "service": "morsi-api", "version": app.version}


@app.get("/api/v1/health/ready", tags=["system"])
def readiness_check() -> dict[str, str]:
    try:
        check_database_connection(get_engine())
    except (RuntimeError, SQLAlchemyError, ValueError) as exc:
        raise HTTPException(status_code=503, detail="Database is not available") from exc
    return {"status": "ready", "database": "connected"}
