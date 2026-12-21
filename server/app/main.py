"""Morsi self-hosted backend API, version 0.5."""
from fastapi import Depends, FastAPI, HTTPException, Query
from sqlalchemy import case, func, select
from sqlalchemy.orm import Session
from sqlalchemy.exc import SQLAlchemyError

from app.auth import router as auth_router
from app.vision import router as vision_router
from app.database import check_database_connection, get_db, get_engine, initialize_database
from app.models import FoodCatalogItem

app = FastAPI(title="Morsi API", description="Self-hosted API for the Morsi food diary and food catalog.", version="0.5.0")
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


_HIDDEN_CATALOG_TERMS = ("baby", "baby food", "babyfood", "infant", "toddler", "pediatric", "baby formula", "infant formula", "junior", "stage 1", "stage 2")


@app.get("/api/v1/foods/search", tags=["foods"])
def search_foods(q: str = Query(min_length=2, max_length=100), limit: int = Query(default=25, ge=1, le=50), db: Session = Depends(get_db)) -> list[dict[str, object]]:
    """Search common foods first and suppress irrelevant pediatric catalog entries."""
    query = q.strip()
    normalized = query.casefold()
    name = func.lower(FoodCatalogItem.name)
    statement = select(FoodCatalogItem).where(
        name.ilike(f"%{query}%"),
        *[~name.ilike(f"%{term}%") for term in _HIDDEN_CATALOG_TERMS],
    ).order_by(
        case((name == normalized, 0), (name.like(normalized + "%"), 1), else_=2),
        func.length(FoodCatalogItem.name).asc(),
        FoodCatalogItem.name.asc(),
    ).limit(limit)
    items = db.scalars(statement).all()
    return [{
        "id": item.id, "source": item.source, "source_id": item.source_id,
        "name": item.name, "brand": item.brand,
        "calories_per_100": item.calories_per_100,
        "protein_per_100": item.protein_per_100,
        "carbohydrates_per_100": item.carbohydrates_per_100,
        "fat_per_100": item.fat_per_100, "basis": "100 g",
    } for item in items]
