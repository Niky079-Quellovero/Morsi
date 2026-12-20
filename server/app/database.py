"""Database connection helpers for the Morsi API."""

import os

from sqlalchemy import create_engine, text
from sqlalchemy.engine import Engine


def create_database_engine() -> Engine:
    """Create the SQLAlchemy engine from the DATABASE_URL environment variable."""
    database_url = os.getenv("DATABASE_URL")
    if not database_url:
        raise RuntimeError("DATABASE_URL is not configured")

    return create_engine(
        database_url,
        pool_pre_ping=True,
        pool_size=5,
        max_overflow=5,
    )


def check_database_connection(engine: Engine) -> bool:
    """Return whether PostgreSQL accepts a simple query."""
    with engine.connect() as connection:
        connection.execute(text("SELECT 1"))
    return True
