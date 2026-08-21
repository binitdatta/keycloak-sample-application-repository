"""
Bearer-token verification for the /api/* resource server.

Verifies signature against Keycloak's JWKS, plus issuer, audience, and
expiry. On success, maps the verified `sub` claim to a provisioned
VendorContact — same check the session-based web login performs.
"""
from __future__ import annotations

import jwt
from flask import current_app
from jwt import PyJWKClient

from vendorgate.extensions import db
from vendorgate.models import VendorContact

_jwks_client: PyJWKClient | None = None


def _get_jwks_client() -> PyJWKClient:
    global _jwks_client
    if _jwks_client is None:
        _jwks_client = PyJWKClient(current_app.config["OIDC_JWKS_URL"])
    return _jwks_client


def verify_access_token(token: str) -> dict:
    signing_key = _get_jwks_client().get_signing_key_from_jwt(token)
    return jwt.decode(
        token,
        signing_key.key,
        algorithms=["RS256"],
        audience=current_app.config["OIDC_API_AUDIENCE"],
        issuer=current_app.config["OIDC_ISSUER"],
        options={"require": ["exp", "iat", "sub"]},
    )


def resolve_bearer_identity(token: str) -> tuple[dict | None, str | None]:
    try:
        claims = verify_access_token(token)
    except jwt.ExpiredSignatureError:
        return None, "token_expired"
    except jwt.PyJWTError as exc:
        current_app.logger.warning("Bearer token rejected: %s", exc)
        return None, "invalid_token"

    subject = claims.get("sub")
    contact = db.session.query(VendorContact).filter_by(keycloak_subject=subject).one_or_none()
    if contact is None or not contact.is_active:
        return None, "not_provisioned"

    return {"token_claims": claims, "contact": contact}, None