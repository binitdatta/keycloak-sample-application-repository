from flask import Blueprint

api_bp = Blueprint("api", __name__, url_prefix="/api")

from vendorgate.api import routes  # noqa: E402,F401  (registers routes)