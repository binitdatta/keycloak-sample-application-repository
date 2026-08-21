# VendorGate SPA (Angular 21)

A single-page companion to the server-rendered `vendorgate` Flask app,
authenticating against the **same Keycloak realm** as a separate, **public**
OIDC client — no client secret ever ships to the browser. Uses the
Authorization Code Flow with mandatory PKCE (S256), and calls the Flask
app's JWT-secured `/api/*` endpoints with a Bearer access token.

## How this fits with the Flask app

| | vendorgate (Flask) | vendorgate-spa (Angular) |
|---|---|---|
| Keycloak client | `vendorgate-webapp` (confidential) | `vendorgate-spa` (public) |
| Flow | Authorization Code + PKCE | Authorization Code + **mandatory** PKCE |
| Client secret | Yes, server-side only | **None** — PKCE replaces it |
| Session | Server-side Flask session cookie | In-memory tokens (keycloak-js), no cookie |
| Talks to | MySQL directly | Flask's `/api/*` (JWT Bearer) |

Both are registered in the same realm (see
`../vendorgate/keycloak/vendorgate-realm.json`) so a login on one client
doesn't interfere with the other's session/token state — they're
independent as far as each app is concerned, but a Keycloak SSO session
means a user who's already logged into one may not even see a login form
when authenticating to the other.

## Prerequisites

- Node.js 20+
- Keycloak 26 with `vendorgate-realm.json` imported (adds the
  `vendorgate-spa` public client alongside `vendorgate-webapp`)
- The Flask app (`../vendorgate`) running on `http://localhost:5000` with
  `OIDC_API_AUDIENCE=vendorgate-api` and
  `CORS_ORIGINS=http://localhost:4200` set in its `.env`

## Install & run

```bash
npm install
npm start          # ng serve --port 4200
```

Visit `http://localhost:4200`. The landing page is public. **Sign in**
redirects to Keycloak; on return, `/dashboard` and `/profile` call the
Flask API with the access token attached automatically.

## Configuration

Keycloak connection and the Flask API base URL live in
`src/environments/environment.ts` (dev) and `environment.prod.ts` (prod) —
not in a `.env` file, since none of these values are secret (a public
client has nothing to hide; the realm/client IDs are visible in every
request Keycloak receives anyway).

```ts
export const environment = {
  apiBaseUrl: 'http://localhost:5000/api',
  keycloak: { url: 'http://localhost:8080', realm: 'vendorgate', clientId: 'vendorgate-spa' },
};
```

## How PKCE works here (no secret required)

1. `KeycloakAuthService.init()` configures `keycloak-js` with
   `pkceMethod: 'S256'`.
2. On `login()`, keycloak-js generates a random `code_verifier`, derives a
   `code_challenge = BASE64URL(SHA256(code_verifier))`, and sends only the
   challenge to Keycloak's `/authorize` endpoint — the verifier stays in
   this browser tab.
3. After the user authenticates and Keycloak redirects back with an
   authorization code, keycloak-js exchanges it at the token endpoint,
   presenting the original `code_verifier`. Keycloak recomputes the
   challenge and rejects the exchange if it doesn't match.
4. Because the client is `publicClient: true` in Keycloak with no
   `clientAuthenticatorType`/secret, this exchange happens with **no
   client credential at all** — PKCE is the only thing binding the code
   exchange to the party that started the login.

## Access-token handling

- Tokens are held in memory inside `keycloak-js`, never written to
  `localStorage` or `sessionStorage` by this app.
- `authInterceptor` (a functional `HttpInterceptorFn`) attaches
  `Authorization: Bearer <token>` only to requests whose URL starts with
  `environment.apiBaseUrl` — Keycloak's own endpoints are handled
  internally by `keycloak-js` and never see this header from our code.
- Before attaching a token, the interceptor calls
  `keycloak.updateToken(30)`, which silently refreshes if the token
  expires within 30 seconds, using the refresh token keycloak-js is
  already holding — components never deal with expiry directly.

## Build for production

```bash
npm run build
```

Output goes to `dist/vendorgate-spa/`. Point `environment.prod.ts` at your
real Keycloak and API URLs before building, and register that origin as a
redirect URI / web origin on the `vendorgate-spa` Keycloak client.
