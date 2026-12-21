"""Morsi self-hosted backend API, version 0.6.2 Alpha.1."""
from fastapi import Depends, FastAPI, HTTPException, Query
from sqlalchemy.exc import SQLAlchemyError

from app.auth import router as auth_router
from app.vision import router as vision_router
from app.database import check_database_connection, get_engine, initialize_database
from app.open_food_facts import search_open_food_facts

app = FastAPI(title="Morsi API", description="Self-hosted API for the Morsi food diary and food catalog.", version="0.6.2-alpha.1")
app.include_router(auth_router)
app.include_router(vision_router)


@app.on_event("startup")
def startup() -> None:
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


@app.get("/api/v1/foods/search", tags=["foods"])
def search_foods(
    q: str = Query(min_length=2, max_length=100),
    limit: int = Query(default=25, ge=1, le=50),
) -> list[dict[str, object]]:
    """Search Italian food products through Open Food Facts."""
    return search_open_food_facts(q, limit)
