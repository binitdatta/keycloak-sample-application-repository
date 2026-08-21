"""JWT-secured REST API consumed by the Angular SPA."""
from __future__ import annotations

from flask import g, jsonify

from vendorgate.api import api_bp
from vendorgate.decorators import jwt_required, jwt_roles_required
from vendorgate.extensions import db
from vendorgate.models import Invoice, PurchaseOrder, Vendor, VendorContact


def _po_json(po: PurchaseOrder) -> dict:
    return {
        "poId": po.po_id,
        "poNumber": po.po_number,
        "description": po.description,
        "totalAmount": str(po.total_amount),
        "status": po.status,
        "issuedDate": po.issued_date.isoformat(),
    }


def _invoice_json(inv: Invoice) -> dict:
    return {
        "invoiceId": inv.invoice_id,
        "invoiceNumber": inv.invoice_number,
        "poId": inv.po_id,
        "amount": str(inv.amount),
        "status": inv.status,
        "submittedAt": inv.submitted_at.isoformat(),
        "paidAt": inv.paid_at.isoformat() if inv.paid_at else None,
    }


def _contact_json(c: VendorContact) -> dict:
    return {
        "contactId": c.contact_id,
        "fullName": c.full_name,
        "email": c.email,
        "portalRole": c.portal_role,
        "isActive": c.is_active,
        "lastLoginAt": c.last_login_at.isoformat() if c.last_login_at else None,
    }


@api_bp.route("/me")
@jwt_required
def me():
    contact = g.vendor_contact
    return jsonify(
        {
            "sub": g.jwt_claims.get("sub"),
            "email": contact.email,
            "fullName": contact.full_name,
            "portalRole": contact.portal_role,
            "vendorId": contact.vendor_id,
            "roles": (g.jwt_claims.get("realm_access") or {}).get("roles", []),
        }
    )


@api_bp.route("/vendor")
@jwt_required
def vendor():
    v = db.session.get(Vendor, g.vendor_contact.vendor_id)
    return jsonify({"vendorId": v.vendor_id, "vendorCode": v.vendor_code, "legalName": v.legal_name, "status": v.status})


@api_bp.route("/purchase-orders")
@jwt_required
def purchase_orders():
    pos = (
        db.session.query(PurchaseOrder)
        .filter_by(vendor_id=g.vendor_contact.vendor_id)
        .order_by(PurchaseOrder.issued_date.desc())
        .all()
    )
    return jsonify([_po_json(po) for po in pos])


@api_bp.route("/invoices")
@jwt_required
def invoices():
    invs = (
        db.session.query(Invoice)
        .filter_by(vendor_id=g.vendor_contact.vendor_id)
        .order_by(Invoice.submitted_at.desc())
        .all()
    )
    return jsonify([_invoice_json(inv) for inv in invs])


@api_bp.route("/admin/contacts")
@jwt_roles_required("vendor_admin")
def admin_contacts():
    contacts = (
        db.session.query(VendorContact)
        .filter_by(vendor_id=g.vendor_contact.vendor_id)
        .order_by(VendorContact.full_name)
        .all()
    )
    return jsonify([_contact_json(c) for c in contacts])