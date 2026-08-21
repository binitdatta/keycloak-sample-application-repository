"""
OIDC Authorization Code Flow with PKCE against Keycloak, via Authlib.

Flow summary:
  1. GET /auth/login     -> Authlib generates a PKCE code_verifier/challenge
                             (S256), stashes it server-side keyed to a signed
                             session cookie, and redirects the browser to
                             Keycloak's /auth endpoint with the challenge,
                             a `state`, and a `nonce`.
  2. User authenticates on Keycloak's own login page (credentials never
     touch this app).
  3. GET /auth/callback  -> Keycloak redirects back with an authorization
                             code. Authlib exchanges it at the token endpoint,
                             presenting the original code_verifier so Keycloak
                             can verify the PKCE challenge, and validates the
                             ID token's signature/nonce/audience/issuer.
  4. We map the verified `sub` claim to a provisioned VendorContact and
     establish a Flask session. No tokens are exposed to the browser/JS.
  5. GET /auth/logout    -> Local session is cleared, then the browser is
                             sent to Keycloak's RP-Initiated Logout endpoint
                             so the Keycloak SSO session is also terminated.
"""
from __future__ import annotations

import datetime as dt
from urllib.parse import urlencode

from authlib.integrations.base_client.errors import OAuthError
from flask import current_app, flash, redirect, request, session, url_for

from vendorgate.auth import auth_bp
from vendorgate.extensions import db, oauth
from vendorgate.models import AuditLog, VendorContact


def _record_audit(subject: str | None, event_type: str, detail: str) -> None:
    try:
        db.session.add(
            AuditLog(
                keycloak_subject=subject,
                event_type=event_type,
                event_detail=detail[:500],
                ip_address=request.headers.get("X-Forwarded-For", request.remote_addr),
                created_at=dt.datetime.utcnow(),
            )
        )
        db.session.commit()
    except Exception:  # audit logging must never break the auth flow
        db.session.rollback()
        current_app.logger.exception("Failed to write audit_log entry")


@auth_bp.route("/login")
def login():
    """Kick off the Authorization Code + PKCE redirect to Keycloak."""
    session["next_url"] = request.args.get("next") or url_for("main.dashboard")
    redirect_uri = current_app.config["OIDC_REDIRECT_URI"]
    # Authlib auto-generates the PKCE code_verifier/code_challenge (S256)
    # because the client was registered with code_challenge_method="S256".
    return oauth.keycloak.authorize_redirect(redirect_uri)


@auth_bp.route("/callback")
def callback():
    """Exchange the authorization code (+ PKCE verifier) for tokens."""
    try:
        token = oauth.keycloak.authorize_access_token()
    except OAuthError as exc:
        current_app.logger.warning("OIDC callback rejected: %s", exc)
        flash("Sign-in failed or was cancelled. Please try again.", "danger")
        return redirect(url_for("main.landing"))

    claims = token.get("userinfo") or {}
    subject = claims.get("sub")
    if not subject:
        flash("Identity provider did not return a valid subject claim.", "danger")
        return redirect(url_for("main.landing"))

    email = claims.get("email")
    name = claims.get("name") or claims.get("preferred_username") or email
    realm_roles = (claims.get("realm_access") or {}).get("roles", [])

    contact = (
        db.session.query(VendorContact)
        .filter_by(keycloak_subject=subject)
        .one_or_none()
    )
    if contact is None or not contact.is_active:
        _record_audit(subject, "ACCESS_DENIED", "No active vendor_contacts row for this identity")
        flash(
            "Your Keycloak identity isn't provisioned for VendorGate. "
            "Contact your vendor administrator.",
            "danger",
        )
        return redirect(url_for("main.landing"))

    contact.last_login_at = dt.datetime.utcnow()
    db.session.commit()

    session.clear()
    session.permanent = True
    session["user"] = {
        "sub": subject,
        "email": email,
        "name": name,
        "roles": realm_roles,
        "vendor_id": contact.vendor_id,
        "contact_id": contact.contact_id,
        "portal_role": contact.portal_role,
    }
    # Retained only server-side (in the signed session), solely to pass as
    # id_token_hint on RP-initiated logout. Never sent to the browser as JS.
    session["id_token"] = token.get("id_token")

    _record_audit(subject, "LOGIN_SUCCESS", f"Session established for {email}")

    next_url = session.pop("next_url", None) or url_for("main.dashboard")
    return redirect(next_url)


@auth_bp.route("/logout")
def logout():
    """Clear the local session, then RP-Initiated Logout at Keycloak."""
    user = session.get("user")
    id_token = session.get("id_token")
    if user:
        _record_audit(user["sub"], "LOGOUT", "User-initiated logout")
    session.clear()

    end_session_endpoint = f"{current_app.config['OIDC_ISSUER']}/protocol/openid-connect/logout"
    params = {"post_logout_redirect_uri": current_app.config["OIDC_POST_LOGOUT_REDIRECT_URI"]}
    if id_token:
        params["id_token_hint"] = id_token
    return redirect(f"{end_session_endpoint}?{urlencode(params)}")
