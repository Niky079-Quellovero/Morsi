"""Tests for the public, non-sensitive health endpoints."""

import pytest
from fastapi.testclient import TestClient

from app import main


@pytest.fixture
def client():
    main._engine = None
    with TestClient(main.app) as test_client:
        yield test_client
    main._engine = None


def test_liveness_returns_api_version(client):
    response = client.get("/api/v1/health")

    assert response.status_code == 200
    assert response.json() == {
        "status": "ok",
        "service": "morsi-api",
        "version": "0.3.0",
    }


def test_readiness_returns_ready_when_database_connects(monkeypatch, client):
    monkeypatch.setattr(main, "create_database_engine", lambda: object())
    monkeypatch.setattr(main, "check_database_connection", lambda engine: True)

    response = client.get("/api/v1/health/ready")

    assert response.status_code == 200
    assert response.json() == {"status": "ready", "database": "connected"}


def test_readiness_returns_503_when_database_is_unavailable(monkeypatch, client):
    def unavailable_database():
        raise RuntimeError("Database configuration is missing")

    monkeypatch.setattr(main, "create_database_engine", unavailable_database)

    response = client.get("/api/v1/health/ready")

    assert response.status_code == 503
    assert response.json() == {"detail": "Database is not available"}
