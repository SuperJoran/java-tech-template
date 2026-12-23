import { ApiError } from './client'

export interface RetryOptions {
  /** Total number of calls, including the first one. */
  attempts: number
  /** Pause between two calls. */
  delayMs: number
}

/**
 * Calls `load` again while it fails with a 404, up to `attempts` calls; any other outcome is returned or thrown at
 * once. For reads that are eventually consistent with a write the user just did (a product created a moment ago only
 * shows up in the storefront once the backend has processed its event).
 */
export async function retryWhileNotFound<T>(
  load: () => Promise<T>,
  { attempts, delayMs }: RetryOptions,
): Promise<T> {
  for (let attempt = 1; ; attempt++) {
    try {
      return await load()
    } catch (error) {
      const notFound = error instanceof ApiError && error.status === 404
      if (!notFound || attempt >= attempts) throw error
      await new Promise((resolve) => setTimeout(resolve, delayMs))
    }
  }
}
