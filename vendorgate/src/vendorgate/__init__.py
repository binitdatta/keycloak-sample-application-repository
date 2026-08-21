"""
VendorGate application factory.

Creating the app via a factory (rather than a module-level `app = Flask(...)`)
keeps config injectable for testing/prod and avoids circular imports between
extensions, blueprints, and models.
"""
from __future__ import annotations

from flask import Flask, render_template
from flask_cors import CORS
from flask_talisman import Talisman

from vendorgate.config import get_config
from vendorgate.extensions import db, oauth


def create_app(config_object=None) -> Flask:
    app = Flask(__name__)
    app.config.from_object(config_object or get_config())

    _init_extensions(app)
    _register_oidc_client(app)
    _register_blueprints(app)
    _register_cors(app)
    _register_error_handlers(app)
    _register_security_headers(app)

    return app


def _init_extensions(app: Flask) -> None:
    db.init_app(app)
    oauth.init_app(app)


def _register_oidc_client(app: Flask) -> None:
    oauth.register(
        name="keycloak",
        client_id=app.config["OIDC_CLIENT_ID"],
        client_secret=app.config["OIDC_CLIENT_SECRET"],
        server_metadata_url=app.config["OIDC_SERVER_METADATA_URL"],
        client_kwargs={
            "scope": app.config["OIDC_SCOPES"],
            "code_challenge_method": "S256",
        },
    )


def _register_blueprints(app: Flask) -> None:
    from vendorgate.api import api_bp
    from vendorgate.auth import auth_bp
    from vendorgate.main import main_bp

    app.register_blueprint(main_bp)
    app.register_blueprint(auth_bp)
    app.register_blueprint(api_bp)


def _register_cors(app: Flask) -> None:
    CORS(
        app,
        resources={r"/api/*": {"origins": app.config["CORS_ORIGINS"]}},
        supports_credentials=False,
        allow_headers=["Authorization", "Content-Type"],
        methods=["GET", "POST", "PUT", "DELETE", "OPTIONS"],
    )


def _register_error_handlers(app: Flask) -> None:
    @app.errorhandler(401)
    def unauthorized(_e):
        return render_template("errors/401.html"), 401

    @app.errorhandler(403)
    def forbidden(_e):
        return render_template("errors/403.html"), 403

    @app.errorhandler(404)
    def not_found(_e):
        return render_template("errors/404.html"), 404


def _register_security_headers(app: Flask) -> None:
    csp = {
        "default-src": "'self'",
        "img-src": ["'self'", "data:"],
        "style-src": ["'self'", "cdn.jsdelivr.net"],
        "script-src": ["'self'", "cdn.jsdelivr.net"],
        "font-src": ["'self'", "cdn.jsdelivr.net"],
    }
    Talisman(
        app,
        content_security_policy=csp,
        force_https=app.config.get("SESSION_COOKIE_SECURE", True),
        strict_transport_security=app.config.get("SESSION_COOKIE_SECURE", True),
    )