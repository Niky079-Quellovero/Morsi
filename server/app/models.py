"""SQLAlchemy models for the Morsi backend."""
from datetime import datetime, timezone

from sqlalchemy import DateTime, Float, Index, Integer, String
from sqlalchemy.orm import DeclarativeBase, Mapped, mapped_column


class Base(DeclarativeBase):
    pass


class User(Base):
    __tablename__ = "users"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, index=True)
    email: Mapped[str] = mapped_column(String(320), unique=True, index=True, nullable=False)
    password_hash: Mapped[str] = mapped_column(String(255), nullable=False)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=lambda: datetime.now(timezone.utc), nullable=False
    )


class FoodCatalogItem(Base):
    __tablename__ = "food_catalog"
    __table_args__ = (
        Index("ix_food_catalog_name", "name"),
        Index("ix_food_catalog_source", "source"),
    )

    id: Mapped[str] = mapped_column(String(80), primary_key=True)
    source: Mapped[str] = mapped_column(String(32), nullable=False)
    source_id: Mapped[str] = mapped_column(String(80), nullable=False)
    name: Mapped[str] = mapped_column(String(500), nullable=False)
    brand: Mapped[str | None] = mapped_column(String(300), nullable=True)
    calories_per_100: Mapped[float] = mapped_column(Float, nullable=False)
    protein_per_100: Mapped[float] = mapped_column(Float, nullable=False)
    carbohydrates_per_100: Mapped[float] = mapped_column(Float, nullable=False)
    fat_per_100: Mapped[float] = mapped_column(Float, nullable=False)
