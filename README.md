# Java Tech Stack

Spring Boot 4 (Spring Modulith) + React 19, with one shared OpenAPI contract and a single Docker image.

```
api/openapi.yaml   shared contract (REPR: one tag = one operation = one endpoint, with its own Request/Response)
backend/           Spring Boot 4.2, Java 25, Spring Modulith 2.2, openapi-generator-maven-plugin (spring, interfaceOnly)
frontend/          Vite + React 19 + TypeScript, types via openapi-typescript, client via openapi-fetch
compose.yaml       PostgreSQL 18 (+ the app under the `app` profile)
Dockerfile         node build -> maven build (frontend in /static) -> JRE runtime
```

Docker is required: PostgreSQL runs in a container for local development, the full stack and the tests.

## Local development

```bash
cd backend && ./mvnw spring-boot:run      # :8080, starts Postgres from compose.yaml (spring-boot-docker-compose)
cd frontend && npm ci && npm run dev      # :5173, proxies /api to :8080
```

`spring-boot:run`, `TestTechStackApplication` and the `app` service in `compose.yaml` activate the Spring profile
`local`, which loads demo data (five products with ids `00000000-0000-0000-0000-00000000000{1..5}`).
Without a profile (the default, e.g. `java -jar`) no demo data is loaded.
The `local` profile also points Docker Compose at `compose.yaml` through an absolute path (Maven resource filtering of
`@project.basedir@` in `application-local.yml`), so starting `TechStackApplication` from IntelliJ works whatever the
working directory is (run a Maven build first so `target/classes` is filtered).

## Full stack

```bash
docker compose --profile app up --build
```

- UI: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui/index.html (shows `/openapi.yaml`)
- Health: http://localhost:8080/actuator/health

The image build skips the tests; run them with `./mvnw verify` in `backend/`.

## Database

- Every module has its own PostgreSQL schema: `catalog`, `orders` and `storefront`. No foreign keys across schemas.
  `public` only holds non-functional infrastructure tables: `flyway_schema_history` and Spring Modulith's event
  publication registry (`event_publication`/`event_publication_archive`). `DatabaseSchemaTests` guards this.
- Schema changes are Flyway migrations, all directly in `backend/src/main/resources/db/migration/` with zero-padded
  sequential version numbers, a double underscore and a descriptive name (`V001__create_catalog_schema.sql`,
  `V002__create_orders_schema.sql`, `V003__create_modulith_event_publication.sql`,
  `V004__create_storefront_schema.sql`, ...). The first migration of a module creates its schema. Never edit a
  migration that already ran.
- Demo data lives in `db/demo-data/R__demo_data.sql` (repeatable, `ON CONFLICT DO NOTHING`); only `application-local.yml`
  adds that location. SQL inserts publish no events, so the script fills every module as the events would have:
  five products in `catalog.product`, their stock in `orders.product_stock`, two orders in `orders.purchase_order`, and
  the same products (with stock and version) and orders in the `storefront` read models. Tests create their own data
  and must not rely on it.
- Every constraint and index has an explicit `pk_`/`fk_`/`uq_`/`ck_`/`ix_` name (see `CODING_STANDARDS.md`);
  `DatabaseSchemaTests` fails on any other name.
- Upgrading an existing dev database: V001–V003 were rewritten before the first release (most recently when the
  stock moved from `catalog` to `orders` and the `storefront` module was added), so remove the volume once with
  `docker compose down -v` (in the project root).
- Tests start their own PostgreSQL through Testcontainers.
- Open Session in View is off (`spring.jpa.open-in-view=false`): load what you need inside the transaction (fetch joins, DTO projections), not in the web layer.

## Contract-first workflow

1. Change `api/openapi.yaml` (new operation = new tag + its own `XxxRequest`/`XxxResponse`).
2. Backend: `./mvnw compile` generates `XxxApi`; implement it in an `XxxEndpoint` class in the right module.
3. Frontend: `npm run generate` (runs automatically on dev/build/test) updates `src/api/schema.d.ts`; add `src/api/endpoints/xxx.ts`.

## Modules

Each business module owns its data, its schema and the events it publishes (in `<module>.events`, exposed as the
named interface `events`). Modules only talk to each other through those events (no synchronous calls, no reads of
each other's tables), published inside the command transaction through Spring Modulith's event publication registry
(`public.event_publication`, the transactional outbox) and consumed by `@ApplicationModuleListener`s.

Dependencies point one way only (no cycles; a listener depends on the publisher):

```
storefront ──► orders ──► catalog
     │                       ▲
     └───────────────────────┘
```

| Module | Role | Commands | Queries | Publishes | Listens to |
|---|---|---|---|---|---|
| `catalog` | write side of the product master data (name, description, price; no stock) | CreateProduct (`CreateProductHandler`) | – | `ProductCreated(productId, name, description, price, initialStock)` | – |
| `orders` | owns orders and stock | PlaceOrder (`PlaceOrderHandler`) | – | `OrderPlaced(orderId, productId, productName, quantity, total, placedAt)`, `StockChanged(productId, stock, version)` | `ProductCreated`: adds the product with its initial stock to `orders.product_stock` (`StockInitializer`) |
| `storefront` | read side (CQRS) | – | ListProducts, GetProduct (`ProductQueries`), ListOrders (`OrderQueries`) | – | `ProductCreated`, `StockChanged` → `storefront.product`; `OrderPlaced` → `storefront.purchase_order` |

- PlaceOrder locks the product's `orders.product_stock` row, checks and lowers the stock and stores the order in one
  transaction (404 unknown product, 409 insufficient stock), so the stock is never oversold.
- Reads are eventually consistent: a product you just created shows up in the storefront (and can be ordered) once
  `ProductCreated` has been processed; until then GetProduct and PlaceOrder answer 404. The frontend's product page
  retries briefly after creating a product. The stock and the order list in the storefront follow shortly after
  each order.
- All listeners are idempotent: they insert keyed by id (`ON CONFLICT DO NOTHING`), and `StockChanged` carries the
  stock's version so the storefront only applies a higher one (duplicate and out-of-order events are ignored).
- `api` holds the generated interfaces/models (OPEN).
- Each REPR endpoint calls exactly one command handler or one query method.

`ModularityTest` verifies the module structure and the dependency direction, and writes documentation to
`target/spring-modulith-docs`.
