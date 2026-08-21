"""
Extension instances, created here (not in app.py) so blueprints and models
can import them without triggering circular imports. Bound to the app via
init_app() inside the application factory.
"""
from authlib.integrations.flask_client import OAuth
from flask_sqlalchemy import SQLAlchemy

db = SQLAlchemy()
oauth = OAuth()
