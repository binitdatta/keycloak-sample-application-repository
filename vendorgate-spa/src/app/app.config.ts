import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, inject, provideAppInitializer } from '@angular/core';
import { provideRouter } from '@angular/router';
import { routes } from './app.routes';
import { authInterceptor } from './core/auth/auth.interceptor';
import { KeycloakAuthService } from './core/auth/keycloak.service';

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes),
    provideHttpClient(withInterceptors([authInterceptor])),
    // Runs KeycloakAuthService.init() (the check-sso silent auth check)
    // before the app renders/navigates, so route guards see an accurate
    // `authenticated` signal on the very first navigation rather than a
    // default `false` that flickers true a moment later.
    provideAppInitializer(() => {
      const auth = inject(KeycloakAuthService);
      return auth.init();
    }),
  ],
};
