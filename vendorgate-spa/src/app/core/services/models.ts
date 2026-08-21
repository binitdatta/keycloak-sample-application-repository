export interface VgMe {
  sub: string;
  email: string;
  fullName: string;
  portalRole: string;
  vendorId: number;
  roles: string[];
}

export interface VgVendor {
  vendorId: number;
  vendorCode: string;
  legalName: string;
  status: string;
}

export interface VgPurchaseOrder {
  poId: number;
  poNumber: string;
  description: string;
  totalAmount: string;
  status: string;
  issuedDate: string;
}

export interface VgInvoice {
  invoiceId: number;
  invoiceNumber: string;
  poId: number;
  amount: string;
  status: string;
  submittedAt: string;
  paidAt: string | null;
}

export interface VgVendorContact {
  contactId: number;
  fullName: string;
  email: string;
  portalRole: string;
  isActive: boolean;
  lastLoginAt: string | null;
}
