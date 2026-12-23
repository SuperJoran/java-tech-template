import { vi } from 'vitest'

export interface RecordedCall {
  method: string
  path: string
  body: unknown
}

type Reply = { status: number; body?: unknown }
type Handler = (call: RecordedCall) => Reply

/**
 * Stubs global fetch with a route table keyed by "METHOD /path".
 * Unknown routes answer 500 so a missing stub fails loudly.
 */
export function mockFetch(routes: Record<string, Reply | Handler>) {
  const calls: RecordedCall[] = []
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const request = input instanceof Request ? input : new Request(String(input), init)
    const path = new URL(request.url, 'http://localhost').pathname
    const text = await request.text()
    const call: RecordedCall = {
      method: request.method,
      path,
      body: text ? (JSON.parse(text) as unknown) : undefined,
    }
    calls.push(call)

    const route = routes[`${call.method} ${call.path}`]
    const reply = typeof route === 'function' ? route(call) : route
    if (!reply) return json(500, { title: 'Unmocked route', detail: `${call.method} ${call.path}` })
    return json(reply.status, reply.body)
  })
  vi.stubGlobal('fetch', fetchMock)
  return { fetchMock, calls }
}

function json(status: number, body: unknown): Response {
  const isProblem = status >= 400
  return new Response(body === undefined ? null : JSON.stringify(body), {
    status,
    headers: { 'Content-Type': isProblem ? 'application/problem+json' : 'application/json' },
  })
}

export const problem = (status: number, title: string, detail: string) => ({
  status,
  body: { type: 'about:blank', title, status, detail },
})
