# What changed from the original codebase

## Before you push this anywhere

The original repo contained **live AWS access keys** (merchant-service, plus a second pair in order-service comments),
a **personal Gmail app password** (auth-service) and a hard-coded JWT secret. These have been removed from the code,
but they are still in the old git history. Ask the owners to **revoke** them in AWS IAM and the Google account, and
start this version as a fresh repository instead of pushing on top of the old history.

## Phase 0: build and run
| Before | Now |
|---|---|
| Each service built separately; merchant-service didn't compile (tests referenced commented-out classes) | Root `pom.xml` builds every module with `mvn verify` |
| Hand-run Jenkins `docker create` steps, `localhost` everywhere | `docker compose up --build` runs everything; services find each other by name via Eureka |
| Secrets in `application.properties` | Environment variables only, with an `.env.example` file |
| `.idea/`, `target/` and a nested `hff-merchant-service.zip` committed | Removed; `.gitignore` added |

## Phase 1: authentication
| Before | Now |
|---|---|
| `role` taken from the sign-up body, so anyone could register as ADMIN | Separate customer and merchant sign-up endpoints; admin seeded from env |
| OTP verification not enforced (`isEnabled()` always true) | Unverified users get 403 at login |
| OTP endpoints needed a JWT the user didn't have yet | OTP endpoints are public |
| `java.util.Random` OTP, plain text, unlimited guesses | `SecureRandom`, hashed, 5-minute expiry, 5 attempts, 60 s resend cooldown |
| No forgot / reset password backend | `/auth/password/forgot` + `/auth/password/reset`; resetting logs out all devices |
| 60-second JWT, one refresh token per user, issuer copied from another project | 15-minute JWT; refresh token per device, hashed, rotated, in an HttpOnly cookie |
| JWT logged on every request; wrong password returned 400 | No token logging; 401 for bad credentials, consistent JSON errors |
| No auth at the gateway; services trusted nobody or everybody | Gateway verifies the JWT and forwards identity headers (stripping spoofed ones); services check role and ownership |

## Phase 2: merchant service
| Before | Now |
|---|---|
| No add / update / delete for products | Full menu CRUD with soft delete and an in-stock toggle, limited to the owner's restaurant |
| `PATCH /profile` could overwrite any restaurant; `GET /profile?email=` leaked any merchant | `/restaurants/me`, tied to the logged-in merchant |
| Raw user input in Mongo `$regex` | Escaped and length-capped |
| Food search leaked other cities' products (`$or` on restaurant name), returned deleted items, N+1 queries | City-scoped, filters deleted/unavailable items, two queries in total |
| Upload wrote `getOriginalFilename()` to disk (path traversal), no type check, hard-coded bucket | Magic-byte type check, 5 MB limit, UUID names; local volume or S3 via the IAM credential chain |
| `Address` had no no-args constructor; prices stored as `Double` | Fixed; prices are `BigDecimal` stored as Decimal128 |

## Phase 3: order service
| Before | Now |
|---|---|
| Only `POST /payment/create`; client sent the amount **and** the status | Orders with items: the server fetches prices, checks availability and opening hours, and computes the delivery fee |
| Gateway routed `/order/**` but the controller was at `/api/v1/payment` | `/api/v1/orders/**` end to end |
| Payment id = orderId + nanoTime (collisions overwrote records) | UUIDs; every payment attempt kept; refund on cancel |
| No order history, status flow, trending or admin data | Customer history, merchant queue and status transitions, trending by city, admin stats |
| Enums stored as ordinals, database called `courses`, `root/root` | `@Enumerated(STRING)`, `hff_orders`, credentials from env, optimistic locking |

## Phase 4: search service
| Before | Now |
|---|---|
| Pass-through proxy to `localhost:8081`; logging aspect crashed outside requests | Reactive aggregator using Eureka names, circuit breakers and a fallback when the order service is down |

## Phase 5: admin
New dashboard: orders and revenue per day, by city, top restaurants and status breakdown.

## Phase 6: client
| Before | Now |
|---|---|
| Most calls hit endpoints that didn't exist; `import { axios }` crash; restaurant id hard-coded `'108'` | One API client matching the real backend; data comes from the logged-in user |
| Tokens in JS-readable cookies; `PrivateRoutes` hard-coded to `false` | Access token in memory, HttpOnly refresh cookie, role-based route guards |
| No cart, checkout, order tracking, customer sign-up or admin page | All added |
| `npm start` dev server in production | Multi-stage build served by nginx, which also proxies `/api` |

## Phase 7: tests and delivery
- Backend: unit tests for OTP, auth, gateway filter, search escaping, image validation, opening hours, order pricing and status rules. Testcontainers integration tests for each database-backed service.
- Front end: Jest tests for the cart, auth state, error handling and components. Cypress end-to-end tests for the full order journey.
- GitHub Actions workflow and an equivalent Jenkinsfile.
- Kubernetes manifests with HPAs, an Ingress and a NetworkPolicy.
