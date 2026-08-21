"""
Production WSGI entrypoint.

    gunicorn -c gunicorn.conf.py wsgi:app
"""
from dotenv import load_dotenv

load_dotenv()  # no-op in prod if real env vars are already injected

from vendorgate import create_app  # noqa: E402

app = create_app()
