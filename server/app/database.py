"""Database connection helpers for the Morsi API."""

import os

from sqlalchemy import URL, create_engine, text
from sqlalchemy.engine import Engine


def create_database_engine() -> Engine:
    """Create the SQLAlchemy engine from explicit database environment values."""
    required = ("DB_USER", "DB_PASSWORD", "DB_NAME")
    missing = [key for key in required if not os.getenv(key)]
    if missing:
        raise RuntimeError(f"Missing database configuration: {', '.join(missing)}")

    database_url = URL.create(
        drivername="postgresql+psycopg",
        username=os.environ["DB_USER"],
        password=os.environ["DB_PASSWORD"],
        host=os.getenv("DB_HOST", "db"),
        port=int(os.getenv("DB_PORT", "5432")),
        database=os.environ["DB_NAME"],
    )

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
