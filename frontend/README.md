# Frontend

React 19 + TypeScript + Vite SPA for my personal Java Tech Stack.

The API types are generated from the shared contract `../api/openapi.yaml`
(openapi-typescript → `src/api/schema.d.ts`, git-ignored) and called with a typed
openapi-fetch client. Following the REPR pattern there is one function per operation in
`src/api/endpoints/`.

## Scripts

| Script             | What it does                                                          |
| ------------------ | --------------------------------------------------------------------- |
| `npm run generate` | Generate `src/api/schema.d.ts` from `../api/openapi.yaml`             |
| `npm run dev`      | Dev server; proxies `/api`, `/actuator`, `/openapi.yaml` to `:8080`   |
| `npm test`         | Vitest + Testing Library (`npm test -- --run` for a single run)       |
| `npm run lint`     | oxlint                                                                |
| `npm run build`    | Typecheck + production build into `dist/`                             |

`generate` runs automatically before `dev`, `test` and `build`.

## Docker

The build needs `../api/openapi.yaml`, so the Docker build context must include the
`api/` folder next to `frontend/`.
