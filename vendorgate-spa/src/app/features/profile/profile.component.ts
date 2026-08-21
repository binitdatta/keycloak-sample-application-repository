import { Component, OnInit, inject, signal } from '@angular/core';
import { VendorApiService } from '../../core/services/vendor-api.service';
import { VgMe } from '../../core/services/models';

@Component({
  selector: 'vg-profile',
  standalone: true,
  templateUrl: './profile.component.html',
})
export class ProfileComponent implements OnInit {
  private api = inject(VendorApiService);
  me = signal<VgMe | null>(null);

  ngOnInit(): void {
    this.api.me().subscribe((m) => this.me.set(m));
  }
}
