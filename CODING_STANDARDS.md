# Coding standards

Rules for all code in this repository. The `catalog`/`orders` domain is sample code that demonstrates these rules.

## Contract first (REPR)

The contract is the source of truth. Never hand-write API DTOs or hand-edit generated code.

1. **Contract.** Edit `api/openapi.yaml`. Every operation gets:
   - its own tag (PascalCase, equal to the operation name, for example `PlaceOrder`) and an `operationId`;
   - its own `XxxRequest` and `XxxResponse` schemas (plus `XxxItem` for list entries). Don't share request or response schemas between operations;
   - errors as `application/problem+json` with the `Problem` schema.
2. **Backend.** `./mvnw compile` generates `XxxApi` in `be.superjoran.techstack.api` and the models in `be.superjoran.techstack.api.model` (under `target/generated-sources`). Implement it as one class per operation: `XxxEndpoint implements XxxApi`, in the owning module's `web` package. Endpoints stay thin: map API models to a command or query of the module and back.
3. **Frontend.** `npm run generate` updates `src/api/schema.d.ts`. It runs automatically before dev, build and test, and the file is git-ignored. Add one function per operation in `src/api/endpoints/xxx.ts` and export it from `src/api/index.ts`.

## Backend

### Modules

- **What a module is.** Spring Modulith modules are the direct subpackages of `be.superjoran.techstack`: `catalog`, `orders`, `storefront` and `api` (`api` is OPEN).
- **Package layout.** Business logic lives in `internal`, endpoints in `web`, and the domain events the module publishes in `events`.
- **Module boundaries.** A module never calls another module's beans, services or repositories, and never reads another module's tables.
  The only part of a module others may use is its `events` package, exposed as a named interface (`@NamedInterface("events")` in its `package-info.java`).
- **Dependencies point one way.** The module dependencies form a directed acyclic graph: `storefront → orders → catalog` (and `storefront → catalog`).
  - A module depends on another one by listening to that module's events; the publisher knows nothing about its listeners.
  - Bidirectional flows are not allowed, also not through events ("A reacts to B's events and B to A's"). Split the responsibilities instead, so that the data flows one way.
    The usual split is write versus read: the modules that own the data handle the commands, and a separate read module (here `storefront`) combines their events into read models for the queries.
  - Shared kernels (a common module with everybody's events) are not used: an event belongs to the module that publishes it.
- **Verification.** `ModularityTest` must stay green: a plain `verify()` (no cycles, only named interfaces of other modules) plus a check of the expected dependency direction.
  It writes docs to `target/spring-modulith-docs`.

### CQRS and domain events

- **Commands and queries are separate.**
  - **Commands** change state and return at most an id or a result value. They are handled by a `@Transactional` command handler or service method
    in the module that owns the data (`catalog`: CreateProduct; `orders`: PlaceOrder).
  - **Queries** never change state. They read from the module's own tables or read model and return records/DTOs.
    In the sample all queries (ListProducts, GetProduct, ListOrders) are served by `storefront`, the read side, from its own read models.
  - Every endpoint maps to exactly one command or one query.
  - Reads are eventually consistent with the writes: right after a command the read side may not show its effect yet (for example a 404 on GetProduct right after CreateProduct).
    Tests wait for it with Awaitility; the frontend retries briefly where the user would otherwise see it.
- **Modules talk to each other only through domain events.**
  - An event describes something that happened, in the past tense (`ProductCreated`, `OrderPlaced`, `StockChanged`). It is an immutable `record` with only ids and values, no entities.
  - Events live in the module that publishes them, in `<module>.events` (`catalog.events`, `orders.events`), exposed as `@NamedInterface("events")`.
    A listener depends on the publisher, never the other way around, so the dependency direction follows the flow of the events.
  - An event carries everything its consumers need (for example `OrderPlaced` includes the product name and the total), so consumers never have to ask the publisher.
- **Data from another module.** A module that needs it keeps its own copy in its own schema, updated from that module's events. It does not query the other module synchronously. Accept that this copy is eventually consistent.
  - `orders` takes a new product with its initial stock from `ProductCreated` into `orders.product_stock`, and owns the stock from then on.
  - `storefront` combines `ProductCreated`, `StockChanged` and `OrderPlaced` into its read models `storefront.product` and `storefront.purchase_order`.
- **Invariants stay within one transaction of the owning module.** A rule like "never sell more than is in stock" is checked and enforced in the command that changes the data,
  not across modules: PlaceOrder locks the `orders.product_stock` row, checks and lowers the stock, and stores the order in one transaction.
- **Outbox pattern (Spring Modulith event publication registry).**
  - Publish with `ApplicationEventPublisher` inside the command's transaction. The registry (`public.event_publication`) stores the event in the same transaction, which makes it the transactional outbox. An event is never lost and never published for a rolled-back change.
  - Consume with `@ApplicationModuleListener` (async, after commit, its own transaction). Listeners must be idempotent, because an event can be delivered more than once (for example on resubmission after a failure). Events can also arrive out of order. The sample shows two techniques, both as a single conditional SQL statement so that concurrent deliveries are safe as well:
    - insert keyed by the event's id and do nothing when it is already there (`INSERT ... ON CONFLICT (id) DO NOTHING`): `ProductCreated` into `orders.product_stock` and `storefront.product`, `OrderPlaced` into `storefront.purchase_order`;
    - send the aggregate's version along and only apply a higher one (`UPDATE ... WHERE version < :version`): `StockChanged` into `storefront.product`.
      An event that overtook the one creating the row (a `StockChanged` before its `ProductCreated`) fails, so its publication stays incomplete and can be resubmitted.
  - Completed publications are deleted (`completion-mode: delete`). Incomplete ones stay in the registry and can be resubmitted.
  - If an event has to leave the application (Kafka, AMQP, ...), use Spring Modulith event externalization (`@Externalized`) on top of the same registry. Never send to a broker directly from a transaction.

### Persistence

- **OSIV is off** (`spring.jpa.open-in-view=false`). Build the result inside the transaction and return records/DTOs. Never return entities to the web layer, and never rely on lazy loading there.
- **Schema changes go through Flyway.** Hibernate only validates (`ddl-auto: validate`).

### Errors

Errors are RFC 9457 `ProblemDetail`. Map domain exceptions to 400/404/409, not 500.

### Comments

No comments in Java code: no Javadoc, no block comments and no line comments, in `src/main/java` and `src/test/java`.
Make the code explain itself through names, and put design rationale in this file. Checkstyle (`backend/checkstyle.xml`)
enforces the rule in `./mvnw verify`. Generated sources are not checked.

### Tests

- **Libraries:** JUnit 5, AssertJ, `MockMvcTester`, Awaitility.
- **Spring tests** use `@Import(TestcontainersConfiguration.class)`, which provides one shared Postgres container.
- **Event flows** are tested per module with `@ApplicationModuleTest` + `Scenario`: publish or trigger the event, then assert the effect.
- **Data:** tests create their own data and never depend on demo data.

### Dependencies

Versions come from the Spring Boot and Spring Modulith BOMs. Don't change versions, the parent or the BOMs as a side effect.

## Database

- **Schemas.** Each module has its own PostgreSQL schema (`catalog`, `orders`, `storefront`), with `@Table(schema = "...")` on every entity.
  - `public` only holds infrastructure: `flyway_schema_history` and Spring Modulith's `event_publication(_archive)`.
  - No foreign keys across schemas. `DatabaseSchemaTests` enforces this, so update it when you add a module or table.
- **Name every constraint and index explicitly.** Never let PostgreSQL generate a name. Use lowercase snake_case with the table name in it:

  | Kind | Name | Example |
  |---|---|---|
  | Primary key | `pk_<table>` | `pk_product` |
  | Foreign key | `fk_<table>_<referenced_table>` | `fk_purchase_order_product_stock` |
  | Unique | `uq_<table>_<columns>` | `uq_product_name` |
  | Check | `ck_<table>_<rule>` | `ck_product_stock_stock_not_negative` |
  | Index | `ix_<table>_<columns>` | `ix_purchase_order_placed_at` |

  - Declare keys as table constraints (`CONSTRAINT pk_product PRIMARY KEY (id)`), not inline (`id UUID PRIMARY KEY`).
  - `NOT NULL` may stay inline.
  - This also applies to infrastructure tables in `public` (for example `pk_event_publication`), except Flyway's `flyway_schema_history`.
  - `DatabaseSchemaTests` checks every constraint and index name in `catalog`, `orders`, `storefront` and `public`.
- **Migrations.** They live flat in `backend/src/main/resources/db/migration/` with the next free zero-padded version and a double underscore, for example `V004__add_order_status.sql`.
  - A new module's first migration creates its schema (`CREATE SCHEMA IF NOT EXISTS ...`).
  - Never edit a migration that has already been released; add a new one.
- **Demo data.** It lives in `db/demo-data/R__demo_data.sql` (repeatable, idempotent) and only loads with the Spring profile `local`.
  - The `local` profile is active for `spring-boot:run`, `TestTechStackApplication` and the compose `app` service.
  - Production (no profile) gets no demo data.
- **Dev config.**
  - `spring-boot-docker-compose` is an optional, dev-only dependency and is not packaged in the jar.
  - The compose file path in `application-local.yml` is Maven-filtered (`@project.basedir@`), so don't replace it with a relative path.

## Frontend

- **API calls** go only through the typed `openapi-fetch` client in `src/api/client.ts`. Errors surface as `ApiError` carrying the `Problem`; show its `detail` to the user.
- **Same-origin requests** (`baseUrl: ''`): in production Spring Boot serves the build from `classpath:/static`, with an SPA fallback to `index.html`.
- **Styling and layout:**
  - plain CSS, no UI library;
  - pages in `src/pages`, reusable parts in `src/components`;
  - tests next to the component (`*.test.tsx`), using the fetch stub from `src/test/mockFetch.ts`.
