#!/usr/bin/env bash
# Local development runner. Requires .env populated from .env.example.
set -euo pipefail

export FLASK_APP="vendorgate:create_app"
export FLASK_ENV="${FLASK_ENV:-development}"

python -m pip install -e ".[dev]" --quiet
flask run --host 0.0.0.0 --port 5000 --reload
