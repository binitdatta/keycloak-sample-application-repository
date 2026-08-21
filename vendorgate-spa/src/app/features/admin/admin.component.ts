import { Component, OnInit, inject, signal } from '@angular/core';
import { VendorApiService } from '../../core/services/vendor-api.service';
import { VgVendorContact } from '../../core/services/models';

@Component({
  selector: 'vg-admin',
  standalone: true,
  templateUrl: './admin.component.html',
})
export class AdminComponent implements OnInit {
  private api = inject(VendorApiService);
  contacts = signal<VgVendorContact[]>([]);
  error = signal<string | null>(null);

  ngOnInit(): void {
    this.api.adminContacts().subscribe({
      next: (c) => this.contacts.set(c),
      // A 403 here means the token's realm_access.roles didn't include
      // vendor_admin — the roleGuard on this route already filters most
      // of this out, but the API is the real enforcement point.
      error: () => this.error.set('Access denied: this account does not carry the vendor_admin role.'),
    });
  }
}
