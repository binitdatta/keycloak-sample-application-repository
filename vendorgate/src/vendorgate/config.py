"""
Application configuration.

All secrets/URLs are sourced from environment variables (see .env.example).
No configuration value is ever hard-coded, so the same image can be promoted
dev -> staging -> prod without code changes.
"""
from __future__ import annotations

import os
from datetime import timedelta


def _bool(name: str, default: str = "0") -> bool:
    return os.environ.get(name, default).strip().lower() in ("1", "true", "yes", "on")


class BaseConfig:
    # --- Flask core -----------------------------------------------------
    SECRET_KEY = os.environ["FLASK_SECRET_KEY"]
    SESSION_COOKIE_HTTPONLY = True
    SESSION_COOKIE_SAMESITE = "Lax"
    SESSION_COOKIE_SECURE = _bool("SESSION_COOKIE_SECURE", "1")
    PERMANENT_SESSION_LIFETIME = timedelta(hours=8)

    # --- OIDC / Keycloak (Authorization Code Flow + PKCE) ---------------
    OIDC_ISSUER = os.environ["OIDC_ISSUER"]
    OIDC_CLIENT_ID = os.environ["OIDC_CLIENT_ID"]
    OIDC_CLIENT_SECRET = os.environ.get("OIDC_CLIENT_SECRET", "")
    OIDC_REDIRECT_URI = os.environ["OIDC_REDIRECT_URI"]
    OIDC_POST_LOGOUT_REDIRECT_URI = os.environ["OIDC_POST_LOGOUT_REDIRECT_URI"]
    OIDC_SCOPES = os.environ.get("OIDC_SCOPES", "openid profile email roles")
    OIDC_SERVER_METADATA_URL = f"{OIDC_ISSUER}/.well-known/openid-configuration"

    OIDC_JWKS_URL = f"{OIDC_ISSUER}/protocol/openid-connect/certs"
    OIDC_API_AUDIENCE = os.environ.get("OIDC_API_AUDIENCE", "vendorgate-api")
    CORS_ORIGINS = [
        o.strip() for o in os.environ.get("CORS_ORIGINS", "http://localhost:4200").split(",") if o.strip()
    ]

    # --- MySQL 8 / SQLAlchemy -------------------------------------------
    # ddl-auto=validate equivalent: the app NEVER creates/alters schema.
    # DDL is owned exclusively by database/ddl.sql, run by the DBA.
    SQLALCHEMY_DATABASE_URI = (
        f"mysql+pymysql://{os.environ['MYSQL_USER']}:{os.environ['MYSQL_PASSWORD']}"
        f"@{os.environ['MYSQL_HOST']}:{os.environ.get('MYSQL_PORT', '3306')}"
        f"/{os.environ['MYSQL_DB']}?charset=utf8mb4"
    )
    SQLALCHEMY_TRACK_MODIFICATIONS = False
    SQLALCHEMY_ECHO = _bool("SQLALCHEMY_ECHO", "0")
    SQLALCHEMY_ENGINE_OPTIONS = {
        "pool_pre_ping": True,
        "pool_recycle": 1800,
    }


class DevelopmentConfig(BaseConfig):
    DEBUG = True
    SESSION_COOKIE_SECURE = False


class ProductionConfig(BaseConfig):
    DEBUG = False
    SESSION_COOKIE_SECURE = True


class TestingConfig(BaseConfig):
    TESTING = True
    WTF_CSRF_ENABLED = False


CONFIG_MAP = {
    "development": DevelopmentConfig,
    "production": ProductionConfig,
    "testing": TestingConfig,
}


def get_config():
    env = os.environ.get("FLASK_ENV", "production")
    return CONFIG_MAP.get(env, ProductionConfig)
