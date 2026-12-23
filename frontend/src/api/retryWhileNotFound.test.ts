import { describe, expect, it, vi } from 'vitest'
import { ApiError } from './client'
import { retryWhileNotFound } from './retryWhileNotFound'

const notFound = () => new ApiError(404, { status: 404, title: 'Product not found' })
const options = { attempts: 3, delayMs: 0 }

describe('retryWhileNotFound', () => {
  it('returns the first successful result after 404s', async () => {
    const load = vi
      .fn<() => Promise<string>>()
      .mockRejectedValueOnce(notFound())
      .mockResolvedValueOnce('found')

    await expect(retryWhileNotFound(load, options)).resolves.toBe('found')
    expect(load).toHaveBeenCalledTimes(2)
  })

  it('gives up with the last 404 after the given number of attempts', async () => {
    const load = vi.fn<() => Promise<string>>().mockRejectedValue(notFound())

    await expect(retryWhileNotFound(load, options)).rejects.toMatchObject({ status: 404 })
    expect(load).toHaveBeenCalledTimes(3)
  })

  it('does not retry other errors', async () => {
    const load = vi
      .fn<() => Promise<string>>()
      .mockRejectedValue(new ApiError(500, { status: 500, title: 'Server error' }))

    await expect(retryWhileNotFound(load, options)).rejects.toMatchObject({ status: 500 })
    expect(load).toHaveBeenCalledTimes(1)
  })
})
