import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { KeycloakAuthService } from './keycloak.service';

/**
 * Functional guard (Angular's modern, non-class-based guard API).
 * By the time this runs, KeycloakAuthService.init() has already resolved
 * (see app.config.ts's provideAppInitializer), so `authenticated` reflects
 * a real check-sso result rather than a default.
 */
export const authGuard: CanActivateFn = () => {
  const auth = inject(KeycloakAuthService);
  if (auth.authenticated()) {
    return true;
  }
  auth.login(window.location.pathname);
  return false;
};

/** Restricts a route to a specific realm role, e.g. vendor_admin. */
export function roleGuard(role: string): CanActivateFn {
  return () => {
    const auth = inject(KeycloakAuthService);
    if (!auth.authenticated()) {
      auth.login(window.location.pathname);
      return false;
    }
    return auth.hasRole(role);
  };
}
