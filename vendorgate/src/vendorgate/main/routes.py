from __future__ import annotations

from flask import render_template, session

from vendorgate.decorators import login_required, roles_required
from vendorgate.extensions import db
from vendorgate.main import main_bp
from vendorgate.models import Invoice, PurchaseOrder, Vendor, VendorContact


@main_bp.route("/")
def landing():
    """Public marketing/architecture page. No auth required."""
    return render_template("landing.html")


@main_bp.route("/dashboard")
@login_required
def dashboard():
    """Vendor-scoped view: every query is filtered by the caller's vendor_id
    from the session, never from client input, so one vendor can never see
    another vendor's data regardless of the identity's role."""
    user = session["user"]
    vendor = db.session.get(Vendor, user["vendor_id"])
    pos = (
        db.session.query(PurchaseOrder)
        .filter_by(vendor_id=user["vendor_id"])
        .order_by(PurchaseOrder.issued_date.desc())
        .all()
    )
    invoices = (
        db.session.query(Invoice)
        .filter_by(vendor_id=user["vendor_id"])
        .order_by(Invoice.submitted_at.desc())
        .all()
    )
    return render_template("dashboard.html", vendor=vendor, pos=pos, invoices=invoices)


@main_bp.route("/profile")
@login_required
def profile():
    user = session["user"]
    contact = db.session.get(VendorContact, user["contact_id"])
    return render_template("profile.html", contact=contact, user=user)


@main_bp.route("/admin")
@login_required
@roles_required("vendor_admin")
def admin():
    """Restricted to identities carrying the vendor_admin realm role."""
    user = session["user"]
    contacts = (
        db.session.query(VendorContact)
        .filter_by(vendor_id=user["vendor_id"])
        .order_by(VendorContact.full_name)
        .all()
    )
    return render_template("admin.html", contacts=contacts)
