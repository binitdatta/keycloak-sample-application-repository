import { Component, inject } from '@angular/core';
import { KeycloakAuthService } from '../../core/auth/keycloak.service';

@Component({
  selector: 'vg-landing',
  standalone: true,
  templateUrl: './landing.component.html',
})
export class LandingComponent {
  auth = inject(KeycloakAuthService);

  login(): void {
    this.auth.login('/dashboard');
  }
}
