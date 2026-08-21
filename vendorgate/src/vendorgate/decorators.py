"""
Route-protection decorators built on Flask session state populated at the
OIDC callback (see auth/routes.py). Deliberately hand-written rather than
pulled from a generic package, so the identity/claims contract stays
explicit and auditable.
"""
from __future__ import annotations

from functools import wraps

from flask import abort, flash, g, jsonify, redirect, request, session, url_for


def login_required(view):
    """Redirect to Keycloak login if there's no authenticated session."""

    @wraps(view)
    def wrapped(*args, **kwargs):
        if not session.get("user"):
            flash("Please sign in to continue.", "warning")
            return redirect(url_for("auth.login", next=request.path))
        return view(*args, **kwargs)

    return wrapped


def roles_required(*allowed_roles: str):
    """
    Restrict a route to identities whose Keycloak realm/client roles
    intersect with `allowed_roles`. Roles are read from the ID token's
    'realm_access.roles' claim, stashed in session at callback time.
    """

    def decorator(view):
        @wraps(view)
        def wrapped(*args, **kwargs):
            user = session.get("user")
            if not user:
                flash("Please sign in to continue.", "warning")
                return redirect(url_for("auth.login"))

            user_roles = set(user.get("roles", []))
            if not user_roles.intersection(allowed_roles):
                abort(403)
            return view(*args, **kwargs)

        return wrapped

    return decorator


# =============================================================================
# JWT bearer-token decorators — used ONLY by the api/ blueprint (the Angular
# SPA's REST calls). Deliberately separate from the session-cookie decorators
# above: a browser tab authenticated via the confidential webapp client has
# no bearing on whether a bearer token presented to /api/* is valid, and vice
# versa. See api/jwt_auth.py for the actual token verification logic.
# =============================================================================


def jwt_required(view):
    """
    Require a valid Keycloak-issued access token in the Authorization header.
    On success, sets g.jwt_claims (decoded token claims) and g.vendor_contact
    (the resolved VendorContact row) for the view to use.
    """
    from vendorgate.api.jwt_auth import resolve_bearer_identity

    @wraps(view)
    def wrapped(*args, **kwargs):
        auth_header = request.headers.get("Authorization", "")
        if not auth_header.startswith("Bearer "):
            return jsonify(error="missing_bearer_token"), 401

        token = auth_header.split(" ", 1)[1].strip()
        claims, error = resolve_bearer_identity(token)
        if error is not None:
            return jsonify(error=error), 401

        g.jwt_claims = claims["token_claims"]
        g.vendor_contact = claims["contact"]
        return view(*args, **kwargs)

    return wrapped


def jwt_roles_required(*allowed_roles: str):
    """API equivalent of roles_required(), checked against g.jwt_claims."""

    def decorator(view):
        @jwt_required
        @wraps(view)
        def wrapped(*args, **kwargs):
            token_roles = set((g.jwt_claims.get("realm_access") or {}).get("roles", []))
            if not token_roles.intersection(allowed_roles):
                return jsonify(error="forbidden"), 403
            return view(*args, **kwargs)

        return wrapped

    return decorator