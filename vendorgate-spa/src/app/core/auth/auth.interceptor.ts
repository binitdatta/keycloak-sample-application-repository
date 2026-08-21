import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { KeycloakAuthService } from './keycloak.service';

/**
 * Attaches "Authorization: Bearer <access_token>" to every request bound
 * for the Flask API. Requests to any other origin (e.g. Keycloak itself,
 * handled internally by keycloak-js) pass through untouched — the token
 * must never be sent anywhere except the resource server that's supposed
 * to validate it.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(environment.apiBaseUrl)) {
    return next(req);
  }

  const auth = inject(KeycloakAuthService);
  return from(auth.getValidAccessToken()).pipe(
    switchMap((token) => {
      const authedReq = token
        ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
        : req;
      return next(authedReq);
    })
  );
};
