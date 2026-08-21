from flask import Blueprint

auth_bp = Blueprint("auth", __name__, url_prefix="/auth")

from vendorgate.auth import routes  # noqa: E402,F401  (registers routes)
