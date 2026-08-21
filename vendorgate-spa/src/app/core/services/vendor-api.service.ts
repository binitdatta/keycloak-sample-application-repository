import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { VgInvoice, VgMe, VgPurchaseOrder, VgVendor, VgVendorContact } from './models';

/**
 * All calls here rely on authInterceptor to attach the Bearer token — this
 * service never touches Keycloak or tokens directly, keeping the two
 * concerns (auth vs. business data) cleanly separated.
 */
@Injectable({ providedIn: 'root' })
export class VendorApiService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  me(): Observable<VgMe> {
    return this.http.get<VgMe>(`${this.base}/me`);
  }

  vendor(): Observable<VgVendor> {
    return this.http.get<VgVendor>(`${this.base}/vendor`);
  }

  purchaseOrders(): Observable<VgPurchaseOrder[]> {
    return this.http.get<VgPurchaseOrder[]>(`${this.base}/purchase-orders`);
  }

  invoices(): Observable<VgInvoice[]> {
    return this.http.get<VgInvoice[]>(`${this.base}/invoices`);
  }

  adminContacts(): Observable<VgVendorContact[]> {
    return this.http.get<VgVendorContact[]>(`${this.base}/admin/contacts`);
  }
}
