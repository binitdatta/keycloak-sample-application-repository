import { Component, OnInit, inject, signal } from '@angular/core';
import { SlicePipe } from '@angular/common';
import { VendorApiService } from '../../core/services/vendor-api.service';
import { VgInvoice, VgPurchaseOrder, VgVendor } from '../../core/services/models';

@Component({
  selector: 'vg-dashboard',
  standalone: true,
  imports: [SlicePipe],
  templateUrl: './dashboard.component.html',
})
export class DashboardComponent implements OnInit {
  private api = inject(VendorApiService);

  vendor = signal<VgVendor | null>(null);
  purchaseOrders = signal<VgPurchaseOrder[]>([]);
  invoices = signal<VgInvoice[]>([]);
  loading = signal(true);
  error = signal<string | null>(null);

  ngOnInit(): void {
    this.api.vendor().subscribe({ next: (v) => this.vendor.set(v) });
    this.api.purchaseOrders().subscribe({
      next: (pos) => this.purchaseOrders.set(pos),
      error: () => this.error.set('Could not load purchase orders.'),
    });
    this.api.invoices().subscribe({
      next: (inv) => {
        this.invoices.set(inv);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Could not load invoices.');
        this.loading.set(false);
      },
    });
  }
}
