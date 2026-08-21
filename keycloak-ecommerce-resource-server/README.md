# Keycloak Ecommerce Resource Server

Spring Boot 3.5.9 / Spring Security 6 OAuth2 Resource Server, backed by MySQL 8 and secured by
Keycloak 26. Domain: Products, Customers, Carts, Orders, Shipments, Checkouts.

**Spring/Hibernate never creates, alters, or drops schema.** `ddl-auto` is set to `validate` and
`spring.sql.init.mode` is `never`. The DBA (or you, locally) runs the two SQL scripts by hand.

---

## 1. Provision MySQL 8

```bash
mysql -u root -p < src/main/resources/db/schema.sql
mysql -u root -p keycloak_ecommerce < src/main/resources/db/seed-data.sql
```

`schema.sql` creates the `keycloak_ecommerce` database, a least-privilege `keycloak_app` application
user (`SELECT/INSERT/UPDATE/DELETE` only — no DDL), and all tables/constraints. `seed-data.sql`
truncates and reloads a realistic dataset: 7 categories (with a parent/child pair), 10 products,
product images, tags, 4 customers with profiles/addresses, carts, orders in different states,
a payment, a shipment, and a completed checkout.

Override credentials via env vars if you don't want the seeded defaults:

```bash
export DB_USERNAME=keycloak_app
export DB_PASSWORD=ChangeMe123!
```

## 2. Import the Keycloak 26 realm

```bash
# Keycloak running locally on :8080
/opt/keycloak/bin/kc.sh import --file keycloak/keycloak-ecommerce-realm.json
```

Or via Admin Console: **Realm settings → Import** and select `keycloak/keycloak-ecommerce-realm.json`.

This creates:

| Object | Details |
|---|---|
| Realm | `keycloak-ecommerce` |
| Realm roles | `ADMIN`, `CUSTOMER`, `MANAGER` |
| Client `keycloak-ecommerce-api` | bearer-only, audience target for the resource server |
| Client `keycloak-ecommerce-service` | confidential, **Client Credentials** grant, service account has `ADMIN` role — this is what you use from curl/Postman for machine-to-machine calls |
| Client `keycloak-ecommerce-webapp` | public, Authorization Code + PKCE for browser/mobile login; Direct Access Grants also on so you can curl a **user** token for dev testing |
| Users | `admin.user` (ADMIN) and `alice.nguyen` / `brian.oconnor` / `carla.mendes` / `devon.patel` (CUSTOMER) — their Keycloak user `id` values are set explicitly to match `customers.keycloak_subject` in `seed-data.sql`, so the seeded data is immediately usable against real tokens |

Default client secret for `keycloak-ecommerce-service` is `keycloak-ecommerce-service-secret` — **rotate this
before using anywhere but local dev.**

## 3. Run the resource server

```bash
export KEYCLOAK_ISSUER_URI=http://localhost:8080/realms/keycloak-ecommerce
mvn spring-boot:run
```

Swagger UI: `http://localhost:8093/swagger-ui.html`
Health check (public): `http://localhost:8093/actuator/health`

---

## 4. Getting tokens

### Client Credentials grant (curl) — machine-to-machine, ADMIN-scoped

```bash
curl -s -X POST \
  "http://localhost:8080/realms/keycloak-ecommerce/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=client_credentials" \
  -d "client_id=keycloak-ecommerce-service" \
  -d "client_secret=keycloak-ecommerce-service-secret" \
  | jq -r .access_token
```

### Client Credentials grant — Postman

1. **Authorization** tab → Type: `OAuth 2.0`
2. Grant Type: `Client Credentials`
3. Access Token URL: `http://localhost:8080/realms/keycloak-ecommerce/protocol/openid-connect/token`
4. Client ID: `keycloak-ecommerce-service`
5. Client Secret: `keycloak-ecommerce-service-secret`
6. Client Authentication: `Send as Basic Auth header`
7. Click **Get New Access Token** → **Use Token**

### Resource Owner Password grant (curl) — get a *user* token, e.g. Alice

```bash
curl -s -X POST \
  "http://localhost:8080/realms/keycloak-ecommerce/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=keycloak-ecommerce-webapp" \
  -d "username=alice.nguyen" \
  -d "password=CustomerPass1!" \
  | jq -r .access_token
```

A Postman collection with all of this pre-wired is at `postman/keycloak-ecommerce.postman_collection.json`
— import it plus set the `baseUrl`, `keycloakUrl` collection variables.

---

## 5. Example API calls

```bash
TOKEN="<paste access_token here>"

# Public: browse the catalog (no token required)
curl http://localhost:8093/api/v1/products?name=NovaBook

# Authenticated: who am I as a domain customer?
curl -H "Authorization: Bearer $TOKEN" http://localhost:8093/api/v1/customers/me

# Add an item to my cart
curl -X POST http://localhost:8093/api/v1/carts/me/items \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"productId": 3, "quantity": 1}'

# Checkout (idempotent by Idempotency-Key in the body)
curl -X POST http://localhost:8093/api/v1/checkouts/me \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{
        "billingAddressId": 2,
        "shippingAddressId": 1,
        "paymentMethod": "CARD",
        "idempotencyKey": "demo-checkout-0001"
      }'

# ADMIN: create a product (needs the client_credentials / admin.user token)
curl -X POST http://localhost:8093/api/v1/products \
  -H "Authorization: Bearer $ADMIN_TOKEN" -H "Content-Type: application/json" \
  -d '{
        "categoryId": 5,
        "sku": "AUD-EARBUD-01",
        "name": "AeroSound True Wireless Earbuds",
        "price": 79.99,
        "currencyCode": "USD",
        "stockQuantity": 150,
        "tagIds": [2]
      }'
```

---

## 6. Schema relationship reference

| Relationship | Example |
|---|---|
| One-to-Many | `Category` → `Product` (also self-referencing `Category` → `Category` for subcategories); `Customer` → `Address`; `Order` → `OrderItem`; `Order` → `Shipment`; `Product` → `ProductImage`; `Cart` → `CartItem` |
| Many-to-One | `Product` → `Category`; `OrderItem` → `Product`; `CartItem` → `Product`; `Shipment` → `Order` |
| One-to-One | `Customer` ↔ `CustomerProfile`; `Customer` ↔ `Cart`; `Order` ↔ `Payment`; `Cart` ↔ `Checkout`; `Checkout` ↔ `Order` (nullable until completed) |
| Many-to-Many | `Product` ↔ `Tag` (via `product_tags` join table) |

## 7. Java ↔ MySQL type mapping used throughout

| MySQL | Java |
|---|---|
| `BIGINT UNSIGNED` (PK/FK) | `Long` |
| `DECIMAL(p,s)` (money, weight) | `BigDecimal` — never `double`/`float` |
| `INT`, `INT UNSIGNED` | `Integer` |
| `TINYINT(1)` | `Boolean` |
| `VARCHAR(n)` | `String` |
| `DATETIME(6)` | `LocalDateTime` |
| `DATE` | `LocalDate` |
| `VARCHAR` + `CHECK (... IN (...))` | Java `enum` with `@Enumerated(EnumType.STRING)` (deliberately **not** native MySQL `ENUM`, which is brittle to evolve and awkward for Hibernate `validate` mode) |

## 8. Notes on production hardening not included here (by design, for POC scope)

- Payment is a stub (`status = PENDING` on checkout) — wire a real gateway webhook to transition it.
- Order number generation uses a random suffix with a uniqueness constraint + 409 on collision;
  swap for a DB sequence or Snowflake ID generator under real concurrency.
- No rate limiting / API gateway layer — put one in front for public exposure.
- Rotate `keycloak-ecommerce-service`'s client secret and store it in a vault, not in the realm JSON.
