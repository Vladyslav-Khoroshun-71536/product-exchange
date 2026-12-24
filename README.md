# Gadget Hub – Product Exchange

Application for the **Cross-Application REST API Integration** assignment (Team Project – IT, Vistula University).

Gadget Hub is a catalogue of tech gadgets. It manages its own products in its own database and exposes them through a REST API. The backend also calls the partner application's REST API and shows the partner's products in a separate, clearly labelled section. If the partner application is down, the local catalogue keeps working and the page shows the partner status and, if available, the last data it received.

## Team and deployments

| | |
|---|---|
| Student | **71536** – Vladyslav Khoroshun ([Vladyslav-Khoroshun-71536](https://github.com/Vladyslav-Khoroshun-71536)) |
| This application | Not deployed publicly, runs locally (see [Deployment](#deployment)) |
| This repository | https://github.com/Vladyslav-Khoroshun-71536/product-exchange |
| Partner student | **73705** – Mykhailo Liebiediev ([Wonkiest29](https://github.com/Wonkiest29)) |
| Partner application | **https://silver.coffeedev.dev** |
| Partner repository | https://github.com/Wonkiest29/silver-lamp |

## Integration

```mermaid
flowchart LR
    U1[Browser] -->|/api/products<br>/api/external/products| A
    subgraph A[Gadget Hub · 71536]
        AC[REST controllers] --> AS[Services]
        AS --> AR[(H2 database A)]
        AS --> PC[PartnerClient<br>RestClient + timeouts]
    end
    PC -- "GET /api/products (HTTP, JSON)" --> B
    subgraph B[Product Exchange · 73705]
        BC[REST controllers] --> BR[(Database B)]
    end
    B -- "GET /api/products (HTTP, JSON)" --> AC
```

- Each application has its **own database**. Neither application reads the other's database directly.
- Data is exchanged **backend to backend** over HTTP. The browser never calls the partner directly.
- The partner address is configured with the `PARTNER_API_URL` environment variable.

### Agreed contract

Both applications expose:

```
GET /api/products
```

and return a JSON array of products:

```json
[
  { "id": 1, "name": "Mechanical keyboard", "description": "Hot-swappable switches, 75% layout", "price": 349.00 }
]
```

| Field | Type | Required |
|---|---|---|
| `id` | number | yes |
| `name` | string | yes |
| `description` | string or `null` | no |
| `price` | number | yes |

Unknown extra fields are ignored. Products without a name are skipped.

### Resilience

| Situation | Behaviour |
|---|---|
| `PARTNER_API_URL` not set | `available: false`, message "Partner API URL is not configured", local catalogue works |
| Partner down, timeout (3 s connect, 5 s read) or HTTP error | `available: false`, error is logged, local catalogue works |
| Partner down after a successful call | `available: false`, `stale: true`, last known partner products are returned with the time they were fetched |
| Partner online | `available: true`, fresh products |

The page refreshes the partner section every 30 seconds and shows the partner status in the sidebar (online, offline, cached data).

## REST API

| Method | Endpoint | Description | Success |
|---|---|---|---|
| GET | `/api/products` | List local products (used by the partner) | 200 |
| GET | `/api/products/{id}` | Get one product | 200 |
| POST | `/api/products` | Create a product | 201 |
| PUT | `/api/products/{id}` | Update a product | 200 |
| DELETE | `/api/products/{id}` | Delete a product | 204 |
| GET | `/api/external/products` | Partner products fetched by this backend | 200 |

Errors: `400` validation error or malformed JSON, `404` unknown product.

### Examples

Create:

```http
POST /api/products
Content-Type: application/json

{"name":"Wireless mouse","description":"Silent clicks, 2.4 GHz","price":89.90}
```

```json
{"id":4,"name":"Wireless mouse","description":"Silent clicks, 2.4 GHz","price":89.90}
```

Validation error:

```json
{
  "timestamp": "2026-12-24T16:30:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/products",
  "fieldErrors": { "name": "Name is required", "price": "Price must not be negative" }
}
```

External products:

```json
{
  "available": true,
  "stale": false,
  "source": "external",
  "message": null,
  "fetchedAt": "2026-12-24T16:30:05Z",
  "products": [ { "id": 7, "name": "Mug", "description": "Ceramic", "price": 12.5 } ]
}
```

More requests: `requests.http`.

## Project structure

| Package | Responsibility |
|---|---|
| `product` | Entity, repository, service, REST controller, validation, demo data |
| `partner` | `PartnerClient` (HTTP call with timeouts), `PartnerService` (fallback and cache), external endpoint |
| `shared` | Error handling, clock configuration |

## Tests

```
./gradlew test
```

| Test | What it checks |
|---|---|
| `ProductControllerTest` | 201 on create, validation errors, malformed JSON, 404 |
| `ProductApiIntegrationTest` | Full CRUD flow on the database, external endpoint without partner |
| `PartnerServiceTest` | Missing configuration, partner online, partner down, cached data after failure |
| `HttpPartnerClientTest` | Real HTTP call to a test server: parsing, HTTP 500, connection refused |

## Run locally

Requirements: JDK 21.

```powershell
$env:PARTNER_API_URL = "https://silver.coffeedev.dev"
.\gradlew.bat bootRun
```

Open http://localhost:8080. Data is stored in `./data/`. Without `PARTNER_API_URL` the application starts normally and shows the partner as not configured.

### Docker

```
cp .env.example .env
docker compose up -d --build
```

The application listens on port `8083` (change `APP_PORT` in `.env`).

## Deployment

| Application | Status |
|---|---|
| Partner application (73705) | Deployed on the partner's own server: https://silver.coffeedev.dev |
| This application (71536) | Not deployed publicly |

This application was not deployed to a public server. The recommended free hosting (Supabase free tier) pauses inactive projects, so the application would most likely be offline by the time it is reviewed. Instead of paying for a separate server for a short assignment, the integration is demonstrated with this repository:

- the application runs locally with `.\gradlew.bat bootRun` and calls the deployed partner application at https://silver.coffeedev.dev;
- the screenshot below shows the local catalogue and the partner catalogue received from the partner's REST API;
- the tests (`HttpPartnerClientTest`, `PartnerServiceTest`) check the HTTP call to the partner and the behaviour when the partner is unavailable;
- the application is ready to deploy with `docker compose up -d --build` (see [Docker](#docker)) and needs only the `PARTNER_API_URL` variable.

## Screenshots

Partner online – local catalogue and products received from https://silver.coffeedev.dev:

![Partner online](docs/screenshots/app.png)

Partner not available – the local catalogue keeps working:

![Partner unavailable](docs/screenshots/partner-unavailable.png)

## Technologies

Java 21 · Spring Boot 3.5 (Web, Data JPA, Validation, RestClient) · H2 · HTML, CSS, JavaScript · JUnit 5, Mockito, MockMvc · Gradle · Docker
