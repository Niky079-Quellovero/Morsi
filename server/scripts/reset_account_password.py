"""Interactively reset one Morsi account password on the self-hosted server.

Run inside the API container:
    python scripts/reset_account_password.py account@example.com
The password is read interactively and is never passed on the command line.
"""
from __future__ import annotations

import argparse
from getpass import getpass

from pwdlib import PasswordHash
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.database import get_engine
from app.models import User


def main() -> int:
    parser = argparse.ArgumentParser(description="Reset a Morsi account password.")
    parser.add_argument("email", help="Email address of the existing Morsi account")
    args = parser.parse_args()
    email = args.email.strip().lower()
    password = getpass("New password (minimum 10 characters): ")
    confirmation = getpass("Repeat new password: ")
    if len(password) < 10:
        parser.error("Password must contain at least 10 characters.")
    if password != confirmation:
        parser.error("The two passwords do not match.")

    with Session(get_engine()) as db:
        user = db.scalar(select(User).where(User.email == email))
        if user is None:
            print(f"No Morsi account found for {email}.")
            return 1
        user.password_hash = PasswordHash.recommended().hash(password)
        db.commit()
    print(f"Password updated for {email}. Sign in again in the Morsi app.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
