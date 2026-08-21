# VendorGate

Enterprise Vendor Access Portal — a Flask 3 / Python 3.12 reference application
secured end-to-end with **Keycloak 26** via **OIDC Authorization Code Flow +
PKCE**, backed by **MySQL 8** through **SQLAlchemy 2.0**.

## Project layout

```
vendorgate/
├── pyproject.toml              # production packaging (src layout)
├── wsgi.py                     # gunicorn entrypoint
├── gunicorn.conf.py
├── run_dev.sh                  # local dev runner (flask run --reload)
├── .env.example                # required environment variables
├── keycloak/
│   └── vendorgate-realm.json   # importable Keycloak 26 realm export
├── database/
│   ├── ddl.sql                 # DBA-owned MySQL 8 schema (never issued by the app)
│   └── seed_data.sql           # matches the realm's seeded users
└── src/vendorgate/
    ├── __init__.py             # application factory
    ├── config.py
    ├── extensions.py           # db, oauth singletons
    ├── decorators.py           # @login_required, @roles_required
    ├── models.py                # SQLAlchemy models mirroring ddl.sql
    ├── auth/                   # OIDC blueprint: /auth/login, /callback, /logout
    ├── main/                   # landing page + protected routes
    ├── templates/              # Bootstrap 5 "Bright Blue" theme
    └── static/css/custom.css
```

## Prerequisites

- Python 3.12
- MySQL 8 reachable from the app
- Keycloak 26 reachable from the app

## 1. Provision Keycloak

Import `keycloak/vendorgate-realm.json` (Admin Console → Realm → Import, or
`kc.sh import`). It creates:

- Realm `vendorgate`
- Confidential client `vendorgate-webapp` with `standardFlowEnabled: true`
  and `pkce.code.challenge.method: S256`
- Realm roles `vendor_admin`, `vendor_user`, `portal_viewer`
- A protocol mapper that puts `realm_access.roles` into the ID token
- Four seeded demo users (temporary password `ChangeMe123!`)

Update the client secret in Keycloak (and `.env`) before using anything
beyond local dev — the checked-in value is a placeholder.

## 2. Provision MySQL

```bash
mysql -u root -p < database/ddl.sql
mysql -u root -p < database/seed_data.sql
```

The seeded `vendor_contacts.keycloak_subject` values match the seeded
Keycloak user IDs 1:1, so the demo users can log in immediately.

## 3. Configure the app

```bash
cp .env.example .env
# edit .env: OIDC_CLIENT_SECRET, MYSQL_*, FLASK_SECRET_KEY, etc.
```

## 4. Run locally

```bash
./run_dev.sh
```

Visit `http://localhost:5000`. The landing page is public; `Sign in` starts
the Authorization Code + PKCE redirect to Keycloak.

## 5. Run in production

```bash
pip install .
gunicorn -c gunicorn.conf.py wsgi:app
```

Set `FLASK_ENV=production`, `SESSION_COOKIE_SECURE=1`, and terminate TLS in
front of Gunicorn (nginx / ALB / ingress controller).

## Security notes

- Tokens never reach the browser or JavaScript — only an opaque, signed,
  HttpOnly session cookie does.
- PKCE (S256) is enforced even though the client is confidential, as
  defense-in-depth against authorization-code interception.
- Route authorization is claims-driven (`realm_access.roles`), not
  hard-coded per user.
- The app's MySQL user is granted DML only — no DDL — schema changes are a
  DBA-controlled, separately reviewed process (`database/ddl.sql`).
- Flask-Talisman applies CSP, HSTS, and standard security headers.
