"""Focused validation tests for account request schemas."""
import pytest
from pydantic import ValidationError

from app.auth import Credentials


def test_credentials_accept_valid_email_and_password():
    value = Credentials(email="Nick@example.com", password="a-long-test-password")
    assert value.email == "Nick@example.com"


def test_credentials_reject_short_password():
    with pytest.raises(ValidationError):
        Credentials(email="nick@example.com", password="short")


def test_credentials_reject_overlong_email():
    with pytest.raises(ValidationError):
        Credentials(email=("a" * 321) + "@example.com", password="a-long-test-password")
