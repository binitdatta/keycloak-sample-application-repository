import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../../environments/environment';

export interface VgUserProfile {
  sub: string;
  name?: string;
  email?: string;
  roles: string[];
}

/**
 * Thin wrapper around keycloak-js configured for the Authorization Code
 * Flow with mandatory PKCE (S256) against a PUBLIC client — no client
 * secret exists anywhere in this bundle, by design: a public SPA client
 * cannot keep a secret confidential, so PKCE is what stands in for one,
 * binding the authorization request to the token exchange.
 *
 * Angular's dependency injection instantiates this once (providedIn:
 * 'root'), and app.config.ts calls init() via an APP_INITIALIZER-style
 * provideAppInitializer before the router starts navigating, so guards
 * and the auth interceptor can rely on `authenticated` already being
 * accurate on first render.
 */
@Injectable({ providedIn: 'root' })
export class KeycloakAuthService {
  private keycloak = new Keycloak({
    url: environment.keycloak.url,
    realm: environment.keycloak.realm,
    clientId: environment.keycloak.clientId,
  });

  /** Reactive signals the rest of the app reads — no manual subscriptions needed. */
  readonly authenticated = signal(false);
  readonly profile = signal<VgUserProfile | null>(null);

  async init(): Promise<void> {
    const authenticated = await this.keycloak.init({
      // 'check-sso' silently checks for an existing Keycloak session via a
      // hidden iframe on load, without forcing a redirect for anonymous
      // visitors landing on the public pages.
      onLoad: 'check-sso',
      silentCheckSsoRedirectUri: window.location.origin + '/silent-check-sso.html',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });

    this.authenticated.set(authenticated);
    if (authenticated) {
      this.syncProfile();
    }

    // Proactively refresh the access token a few seconds before it expires,
    // rather than waiting for a 401 from the API and reacting to it.
    this.keycloak.onTokenExpired = () => {
      this.keycloak
        .updateToken(30)
        .then(() => this.syncProfile())
        .catch(() => this.logout());
    };
  }

  private syncProfile(): void {
    const parsed = this.keycloak.tokenParsed as
      | { sub?: string; name?: string; email?: string; realm_access?: { roles?: string[] } }
      | undefined;
    if (!parsed) {
      this.profile.set(null);
      return;
    }
    this.profile.set({
      sub: parsed.sub ?? '',
      name: parsed.name,
      email: parsed.email,
      roles: parsed.realm_access?.roles ?? [],
    });
  }

  /**
   * Kicks off the Authorization Code + PKCE redirect to Keycloak.
   * keycloak-js generates the code_verifier, derives the S256
   * code_challenge, and stores the verifier (sessionStorage) keyed to the
   * `state` parameter, so it can be replayed at the token exchange step
   * after Keycloak redirects back to this origin.
   */
  login(redirectPath = '/dashboard'): void {
    this.keycloak.login({ redirectUri: window.location.origin + redirectPath });
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin + '/' });
  }

  hasRole(role: string): boolean {
    return this.profile()?.roles.includes(role) ?? false;
  }

  /**
   * Returns a valid (auto-refreshed if needed) access token, or null if
   * not authenticated. Used by the HTTP interceptor — never read directly
   * by feature components, which should just call the API service.
   */
  async getValidAccessToken(): Promise<string | null> {
    if (!this.keycloak.authenticated) {
      return null;
    }
    try {
      // Refreshes only if the token expires within 30s; otherwise no-op.
      await this.keycloak.updateToken(30);
      return this.keycloak.token ?? null;
    } catch {
      this.logout();
      return null;
    }
  }
}
