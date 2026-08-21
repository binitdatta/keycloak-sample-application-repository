"""
SQLAlchemy models mapped 1:1 to database/ddl.sql.

These models NEVER drive schema creation (no db.create_all() is called
anywhere in the app). The DDL is owned by the DBA; this file only mirrors it.
Column types are chosen to match MySQL exactly:
    DECIMAL(14,2)  -> Numeric(14, 2)   (never Float, to avoid rounding drift)
    CHAR(n)        -> String(n) with mysql_collate / fixed-length CHAR
    TINYINT(1)     -> Boolean
    DATETIME(6)    -> DateTime(timezone=False) with microsecond precision
"""
from __future__ import annotations

import datetime as dt

from sqlalchemy import (
    CHAR,
    DECIMAL,
    Boolean,
    Date,
    DateTime,
    ForeignKey,
    String,
)
from sqlalchemy.orm import Mapped, mapped_column, relationship

from vendorgate.extensions import db


class Vendor(db.Model):
    __tablename__ = "vendors"

    vendor_id: Mapped[int] = mapped_column(primary_key=True, autoincrement=True)
    vendor_code: Mapped[str] = mapped_column(CHAR(10), nullable=False, unique=True)
    legal_name: Mapped[str] = mapped_column(String(200), nullable=False)
    status: Mapped[str] = mapped_column(String(20), nullable=False, default="ACTIVE")
    created_at: Mapped[dt.datetime] = mapped_column(DateTime, nullable=False)
    updated_at: Mapped[dt.datetime] = mapped_column(DateTime, nullable=False)

    contacts: Mapped[list["VendorContact"]] = relationship(back_populates="vendor")
    purchase_orders: Mapped[list["PurchaseOrder"]] = relationship(back_populates="vendor")
    invoices: Mapped[list["Invoice"]] = relationship(back_populates="vendor")


class VendorContact(db.Model):
    """One row per Keycloak identity (keyed on the OIDC 'sub' claim)."""

    __tablename__ = "vendor_contacts"

    contact_id: Mapped[int] = mapped_column(primary_key=True, autoincrement=True)
    vendor_id: Mapped[int] = mapped_column(ForeignKey("vendors.vendor_id"), nullable=False)
    keycloak_subject: Mapped[str] = mapped_column(CHAR(36), nullable=False, unique=True)
    email: Mapped[str] = mapped_column(String(255), nullable=False)
    full_name: Mapped[str] = mapped_column(String(150), nullable=False)
    portal_role: Mapped[str] = mapped_column(String(30), nullable=False, default="vendor_user")
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[dt.datetime] = mapped_column(DateTime, nullable=False)
    last_login_at: Mapped[dt.datetime | None] = mapped_column(DateTime, nullable=True)

    vendor: Mapped["Vendor"] = relationship(back_populates="contacts")


class PurchaseOrder(db.Model):
    __tablename__ = "purchase_orders"

    po_id: Mapped[int] = mapped_column(primary_key=True, autoincrement=True)
    po_number: Mapped[str] = mapped_column(CHAR(12), nullable=False, unique=True)
    vendor_id: Mapped[int] = mapped_column(ForeignKey("vendors.vendor_id"), nullable=False)
    description: Mapped[str] = mapped_column(String(500), nullable=False)
    total_amount: Mapped[DECIMAL] = mapped_column(DECIMAL(14, 2), nullable=False)
    status: Mapped[str] = mapped_column(String(20), nullable=False, default="OPEN")
    issued_date: Mapped[dt.date] = mapped_column(Date, nullable=False)
    created_at: Mapped[dt.datetime] = mapped_column(DateTime, nullable=False)

    vendor: Mapped["Vendor"] = relationship(back_populates="purchase_orders")
    invoices: Mapped[list["Invoice"]] = relationship(back_populates="purchase_order")


class Invoice(db.Model):
    __tablename__ = "invoices"

    invoice_id: Mapped[int] = mapped_column(primary_key=True, autoincrement=True)
    invoice_number: Mapped[str] = mapped_column(CHAR(12), nullable=False, unique=True)
    po_id: Mapped[int] = mapped_column(ForeignKey("purchase_orders.po_id"), nullable=False)
    vendor_id: Mapped[int] = mapped_column(ForeignKey("vendors.vendor_id"), nullable=False)
    amount: Mapped[DECIMAL] = mapped_column(DECIMAL(14, 2), nullable=False)
    status: Mapped[str] = mapped_column(String(20), nullable=False, default="SUBMITTED")
    submitted_at: Mapped[dt.datetime] = mapped_column(DateTime, nullable=False)
    paid_at: Mapped[dt.datetime | None] = mapped_column(DateTime, nullable=True)

    vendor: Mapped["Vendor"] = relationship(back_populates="invoices")
    purchase_order: Mapped["PurchaseOrder"] = relationship(back_populates="invoices")


class AuditLog(db.Model):
    """Append-only. The app only ever INSERTs and SELECTs this table."""

    __tablename__ = "audit_log"

    audit_id: Mapped[int] = mapped_column(primary_key=True, autoincrement=True)
    keycloak_subject: Mapped[str | None] = mapped_column(CHAR(36), nullable=True)
    event_type: Mapped[str] = mapped_column(String(40), nullable=False)
    event_detail: Mapped[str | None] = mapped_column(String(500), nullable=True)
    ip_address: Mapped[str | None] = mapped_column(String(45), nullable=True)
    created_at: Mapped[dt.datetime] = mapped_column(DateTime, nullable=False)
