import createClient from 'openapi-fetch'
import type { components, paths } from './schema'

export type Schemas = components['schemas']
export type Problem = Schemas['Problem']

/**
 * Typed client for the shared contract (../api/openapi.yaml).
 * Same origin: the Vite dev server proxies /api, in production the backend serves the SPA.
 * `fetch` is resolved per call so tests can stub `globalThis.fetch`.
 */
export const client = createClient<paths>({
  baseUrl: '',
  fetch: (request) => globalThis.fetch(request),
})

/** Error thrown by the endpoint functions; carries the RFC 9457 Problem of the backend. */
export class ApiError extends Error {
  readonly status: number
  readonly problem: Problem

  constructor(status: number, problem: Problem | undefined) {
    const fallback = `Request failed with status ${status}`
    super(problem?.detail ?? problem?.title ?? fallback)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem ?? { status, title: fallback }
  }
}

/** Unwraps an openapi-fetch result: returns the data or throws an {@link ApiError}. */
export function unwrap<T>(result: { data?: T; error?: unknown; response: Response }): T {
  if (result.error !== undefined || result.data === undefined) {
    throw new ApiError(result.response.status, asProblem(result.error))
  }
  return result.data
}

function asProblem(error: unknown): Problem | undefined {
  return typeof error === 'object' && error !== null ? (error as Problem) : undefined
}
