import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'

/**
 * Browsers resolve relative request URLs against the page location; Node's Request
 * (used under jsdom) does not. The API client uses baseUrl '' (same origin), so mimic
 * the browser here instead of changing production code.
 */
const NodeRequest = globalThis.Request
globalThis.Request = class extends NodeRequest {
  constructor(input: RequestInfo | URL, init?: RequestInit) {
    super(typeof input === 'string' ? new URL(input, window.location.href) : input, init)
  }
}

afterEach(() => {
  cleanup()
})
