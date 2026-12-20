"""Account request validation and authentication integration tests."""
import pytest
from fastapi.testclient import TestClient
from pydantic import ValidationError
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker
from sqlalchemy.pool import StaticPool

from app.auth import Credentials
from app.database import get_db
from app.main import app
from app.models import Base


@pytest.fixture
def client(monkeypatch):
    monkeypatch.setenv("MORSI_JWT_SECRET", "test-secret-value-that-is-long-enough-for-hmac")
    engine = create_engine(
        "sqlite+pysqlite://",
        connect_args={"check_same_thread": False},
        poolclass=StaticPool,
    )
    Base.metadata.create_all(bind=engine)
    testing_session = sessionmaker(bind=engine, autoflush=False, autocommit=False)

    def override_get_db():
        db = testing_session()
        try:
            yield db
        finally:
            db.close()

    app.dependency_overrides[get_db] = override_get_db
    with TestClient(app) as test_client:
        yield test_client
    app.dependency_overrides.clear()
    engine.dispose()


def test_credentials_accept_valid_email_and_password():
    value = Credentials(email="Nick@example.com", password="a-long-test-password")
    assert value.email == "Nick@example.com"


def test_credentials_reject_short_password():
    with pytest.raises(ValidationError):
        Credentials(email="nick@example.com", password="short")


def test_credentials_reject_overlong_email():
    with pytest.raises(ValidationError):
        Credentials(email=("a" * 321) + "@example.com", password="a-long-test-password")


def test_register_login_and_current_account(client):
    registered = client.post(
        "/api/v1/auth/register",
        json={"email": "Nick@example.com", "password": "a-long-test-password"},
    )
    assert registered.status_code == 201
    token = registered.json()["access_token"]
    assert registered.json()["user"]["email"] == "nick@example.com"

    current = client.get("/api/v1/auth/me", headers={"Authorization": f"Bearer {token}"})
    assert current.status_code == 200
    assert current.json()["email"] == "nick@example.com"

    logged_in = client.post(
        "/api/v1/auth/login",
        json={"email": "NICK@example.com", "password": "a-long-test-password"},
    )
    assert logged_in.status_code == 200
    assert logged_in.json()["user"]["email"] == "nick@example.com"


def test_duplicate_registration_is_rejected(client):
    payload = {"email": "nick@example.com", "password": "a-long-test-password"}
    assert client.post("/api/v1/auth/register", json=payload).status_code == 201
    duplicate = client.post("/api/v1/auth/register", json=payload)
    assert duplicate.status_code == 409


def test_me_requires_a_valid_token(client):
    assert client.get("/api/v1/auth/me").status_code == 401
    assert client.get(
        "/api/v1/auth/me",
        headers={"Authorization": "Bearer not-a-valid-token"},
    ).status_code == 401
