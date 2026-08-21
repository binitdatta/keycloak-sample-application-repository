import { Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { KeycloakAuthService } from './core/auth/keycloak.service';

@Component({
  selector: 'vg-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink],
  templateUrl: './app.component.html',
})
export class AppComponent {
  auth = inject(KeycloakAuthService);

  login(): void {
    this.auth.login('/dashboard');
  }

  logout(): void {
    this.auth.logout();
  }
}
