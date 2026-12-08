# Hungry 4 Food

A food-ordering platform in the style of Zomato or Swiggy, built as Spring Boot microservices with a React front end.

![Hungry 4 Food on laptop, tablet and phone](docs/images/ui-preview.jpg)
<sub>UI preview from the original design. The current screens keep the same layout and responsive behaviour.</sub>

## Who it's for

![Roles and features](docs/images/roles-and-features.jpg)

| Role | What they can do |
|---|---|
| **Foodies (customers)** | Search by dish or restaurant in their city, see what's trending, order from a menu, pay through a simulated gateway, and track or cancel orders |
| **Restaurant owners** | Register a restaurant, manage the menu with photos, prices and stock, and move orders through *Accept → Preparing → Out for delivery → Delivered* |
| **Admin** | See orders, revenue, top restaurants and a city-wise breakdown |

## Architecture

### Backend services

![Backend microservices](docs/images/microservices.jpg)

### How requests flow

```mermaid
flowchart LR
    B[Browser] --> C["hff-client<br/>React + nginx :3000"]
    C -- /api --> G["hff-api-gateway :8081<br/>JWT check · CORS · circuit breakers"]
    G --> A["hff-auth-service<br/>MongoDB"]
    G --> M["hff-merchant-service<br/>MongoDB · image storage"]
    G --> O["hff-order-service<br/>MySQL"]
    G --> S["hff-search-service<br/>read-side aggregator"]
    O -- menu & prices --> M
    S --> M
    S -- trending --> O
    E[(hff-eureka-server)] -.service discovery.- G & A & M & O & S
```

| Service | Port | Owns | What it does |
|---|---|---|---|
| `hff-eureka-server` | 8761 | – | Service discovery |
| `hff-api-gateway` | 8081 | – | Single entry point. Verifies the access token once and forwards `X-User-Id / X-User-Email / X-User-Role`. Strips those headers from client requests so they can't be forged. Per-service circuit breakers with fallbacks. |
| `hff-auth-service` | 8085 | users, refresh tokens (MongoDB) | Sign-up (customer / merchant), email OTP verification, login, refresh, logout, forgot / reset password |
| `hff-merchant-service` | 8086 | restaurants, products (MongoDB) | Restaurant profile and menu CRUD (owner-only), public menus, city/dish search, image upload (local volume or S3) |
| `hff-order-service` | 8087 | orders, items, payments (MySQL) | Orders priced on the server, mock payment, status workflow, order history, trending, admin stats |
| `hff-search-service` | 8088 | – | Combines restaurant data with order-based trending; falls back to the catalogue if the order service is down |
| `hff-client` | 3000 | – | React 18, Ant Design, Tailwind, Redux |

### Cloud deployment design

These diagrams show the target AWS deployment the project was designed for.

![AWS architecture](docs/images/aws-architecture.jpg)

Users reach the app through Route 53, WAF and CloudFront. An Application Load Balancer in the public subnets sends
traffic to Kubernetes worker nodes in private subnets across two Availability Zones. MongoDB and Amazon RDS (MySQL)
sit in the private subnets, and S3 stores menu images.

![Kubernetes cluster](docs/images/kubernetes-cluster.jpg)

Inside the cluster, the services run in the `ns-hff` namespace across two node pools, with Horizontal Pod
Autoscalers and AWS Auto Scaling for the nodes. The design adds Istio with Prometheus and Grafana for the service
mesh and metrics, Zipkin for tracing, and the ELK stack for centralised logs.

**What this repo includes today:** the Kubernetes manifests in [`k8s/`](k8s): Deployments, Services, HPAs, an
Ingress, a NetworkPolicy, and S3 image storage through an IAM role. It also includes `docker-compose.yml` for running
everything locally. The AWS networking (VPC, WAF, CloudFront, RDS) and the observability stack (Istio, Prometheus,
Grafana, Zipkin, ELK) are part of the design and still need their own infrastructure code, such as Terraform or Helm.

## Run it

Needs Docker Desktop (or Docker Engine with Compose v2).

```bash
cp .env.example .env        # set JWT_SECRET to a long random string (openssl rand -base64 48)
docker compose up --build   # first build takes a few minutes
```

Open **http://localhost:3000**. Eureka's dashboard is at http://localhost:8761 and the combined Swagger UI at
http://localhost:8081/swagger-ui.html.

### Demo accounts (password `Demo@12345`)

| Email | Role | Notes |
|---|---|---|
| `customer@hff.local` | Customer | |
| `merchant1@hff.local` … `merchant6@hff.local` | Restaurant owner | merchant1 owns *Biryani Bliss* (Bengaluru) |
| `admin@hff.local` (password from `ADMIN_PASSWORD`) | Admin | |

Six demo restaurants across Bengaluru, Mumbai and Delhi are created on first start. Turn this off with
`SEED_DEMO_DATA=false`.

**OTP emails:** without `MAIL_HOST` set, sign-up and reset codes are printed in the auth-service log:

```bash
docker compose logs -f auth-service | grep OTP
```

### Try the whole flow

1. Log in as `customer@hff.local`, search **biryani** in Bengaluru, add a dish, check out with UPI and press **Pay**.
2. Log in as `merchant1@hff.local` in another browser or a private window, then open **Incoming orders** and press **Accept**.
3. The customer's order page updates by itself within 15 seconds.
4. Log in as the admin to see the dashboard.

## API overview

All routes go through the gateway at `/api/v1`. 🔓 = no token needed.

| Method & path | Who |
|---|---|
| `POST /auth/register` · `/auth/register/merchant` · `/auth/otp/verify` · `/auth/otp/resend` | 🔓 |
| `POST /auth/login` · `/auth/refresh` · `/auth/logout` · `/auth/password/forgot` · `/auth/password/reset` | 🔓 |
| `GET /search/cities` · `/search/trending?city=` · `/search/restaurants?city=&q=` · `/search/food?city=&q=&veg=` | 🔓 |
| `GET /merchant/restaurants/{id}/menu` | 🔓 |
| `GET/PUT /merchant/restaurants/me` · `POST /merchant/restaurants` | Merchant |
| `GET /merchant/products/me` · `POST /merchant/products` · `PUT/DELETE /merchant/products/{id}` | Merchant (own items only) |
| `POST /orders` · `POST /orders/{id}/pay` · `POST /orders/{id}/cancel` · `GET /orders/me` | Customer |
| `GET /orders/restaurant?scope=active\|all` · `PATCH /orders/{id}/status` | Merchant (own restaurant only) |
| `GET /orders/{id}` | The customer, the restaurant, or an admin |
| `GET /orders/admin/stats?days=` | Admin |

## Security model

- **Passwords** are stored as BCrypt hashes. **OTPs** are 6 digits from `SecureRandom`, stored hashed, valid for 5 minutes, with at most 5 attempts and one resend per minute.
- **Roles can't be chosen by the client.** Customer and merchant sign-ups use different endpoints, and the admin account is seeded from environment variables.
- **Unverified accounts can't log in.**
- **Tokens:** a 15-minute JWT access token is held only in browser memory. A 7-day refresh token is sent as an `HttpOnly; SameSite=Strict` cookie, stored hashed in the database, rotated on every use and revoked on logout and password reset.
- **The gateway does authentication:** it verifies the JWT once. Services do authorization: each checks the role and ownership (a merchant can only touch their own restaurant, products and orders; a customer only their own orders). Anything that isn't yours returns 404, not 403, so ids can't be probed.
- **The server decides prices.** An order carries only product ids and quantities, and the order service fetches current prices, availability and opening hours from the merchant service.
- **Search input is regex-escaped** before it reaches MongoDB, which blocks `.*` dumps and ReDoS.
- **Image uploads** are checked by their real file bytes (JPEG/PNG/WEBP), limited to 5 MB and renamed to a UUID. The uploaded file name is never used.
- **No secrets in the repo.** Everything comes from environment variables, and S3 uses the standard AWS credential chain (an IAM role in production).

## What is simulated

- **Payments.** `MockPaymentGateway` stands in for Razorpay or Stripe. The amount and result are decided on the server. "Simulate a failed payment" tests the failure path, and unpaid online orders are cancelled after 15 minutes.
- **Delivery.** There are no delivery partners. The restaurant marks the order out for delivery and then delivered.

## Development

| Task | Command |
|---|---|
| Build and test all backend services | `mvn verify` (Java 17, Maven 3.9). Integration tests use Testcontainers and are skipped when Docker isn't running. |
| One service locally | `mvn -pl hff-auth-service spring-boot:run` (needs Mongo/MySQL; `docker compose up mongo mysql eureka` gives you those) |
| Front end | `cd hff-client && npm ci && npm start`. It proxies `/api` to the gateway on :8081. |
| Front-end tests | `npm run test:ci`, plus `npm run cy:run` against a running stack |
| CI | `.github/workflows/ci.yml` (GitHub Actions) or `Jenkinsfile` |
| Kubernetes | `k8s/`: Deployments, Services, HPAs, Ingress, NetworkPolicy. Create the `hff-secrets` secret first (see `k8s/secrets.example.yaml`), then `kubectl apply -k k8s/`. |

See `CHANGES.md` for what was fixed compared with the original version.
