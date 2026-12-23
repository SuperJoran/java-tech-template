# AGENTS.md

This is a **template repo**: the `catalog`/`orders` domain is
sample code showing the patterns, not a product. Follow the patterns; don't fix the sample's business logic unless asked.
See `README.md` for the human-oriented overview.

## Stack

| Part | Tech |
|---|---|
| Contract | `api/openapi.yaml` (OpenAPI 3.0), shared by backend and frontend |
| Backend | `backend/`: Java 25, Spring Boot 4.2, Spring Modulith 2.2, Spring Data JPA, Flyway, PostgreSQL 18, openapi-generator-maven-plugin (`spring`, `interfaceOnly`) |
| Frontend | `frontend/`: React 19, Vite, TypeScript (strict, pinned to 5.9 for openapi-typescript), openapi-typescript + openapi-fetch, react-router, Vitest, oxlint |
| Runtime | `Dockerfile` (node → maven → JRE), `compose.yaml` (Postgres; the app under profile `app`) |

Docker must be running: local dev, the full stack and the backend tests all need it.

## Commands

```bash
# backend (from backend/)
./mvnw verify                       # build + all tests (Testcontainers Postgres)
./mvnw test -Dtest=EndpointTests    # one test class
./mvnw spring-boot:run              # :8080, profile local, starts Postgres from ../compose.yaml

# frontend (from frontend/)
npm ci
npm run lint && npm test -- --run && npm run build
npm run dev                         # :5173, proxies /api, /actuator, /openapi.yaml to :8080

# full stack (from the root)
docker compose --profile app up --build
docker compose down -v              # reset the dev database
```

A change is done when `./mvnw verify` (backend) and `npm run lint && npm test -- --run && npm run build` (frontend)
are green for the parts you touched. For changes to `Dockerfile`, `compose.yaml` or the contract, also check
`docker compose --profile app up --build` and `/actuator/health`.

CI (`.github/workflows/build.yml`) runs the same backend and frontend checks plus a Docker image build on every push to
`main` and on every pull request.

## Coding standards

**Read and follow [`CODING_STANDARDS.md`](CODING_STANDARDS.md) before you change code.** It covers:
- the contract-first REPR workflow;
- module boundaries, CQRS and inter-module communication through domain events with the outbox pattern;
- persistence (OSIV off), errors and tests;
- database schemas, constraint naming and migrations;
- the frontend.

When a request conflicts with it, point that out instead of silently deviating.

## Git

- `main` is the default branch. Work on a branch (`feature/...`, `fix/...`), not directly on `main`.
- Conventional Commits (`feat:`, `fix:`, `chore:`, ...), one logical change per commit.
- Commit or push only when asked.
- Never commit generated or build output:
  - `target/`, `dist/`, `node_modules/`;
  - `frontend/src/api/schema.d.ts`;
  - `backend/src/main/resources/static/`, which the Docker build fills.
