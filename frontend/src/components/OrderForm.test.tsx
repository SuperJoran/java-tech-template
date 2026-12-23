import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { mockFetch, problem } from '../test/mockFetch'
import { OrderForm } from './OrderForm'

const productId = '7f1d2c3e-1111-4222-8333-944455556666'

async function order(quantity: string) {
  const user = userEvent.setup()
  const input = screen.getByLabelText('Quantity')
  await user.clear(input)
  await user.type(input, quantity)
  await user.click(screen.getByRole('button', { name: 'Place order' }))
}

describe('OrderForm', () => {
  it('posts the order and reports the total', async () => {
    const { calls } = mockFetch({
      'POST /api/orders': { status: 201, body: { id: 'o-1', total: 59.97 } },
    })
    const onOrdered = vi.fn()
    render(<OrderForm productId={productId} onOrdered={onOrdered} />)

    await order('3')

    expect(await screen.findByRole('status')).toHaveTextContent('Total: 59.97')
    expect(calls).toEqual([
      { method: 'POST', path: '/api/orders', body: { productId, quantity: 3 } },
    ])
    expect(onOrdered).toHaveBeenCalledWith({ id: 'o-1', total: 59.97 })
  })

  it.each([
    [409, 'Conflict', 'Not enough stock for product: requested 5, available 2'],
    [404, 'Not Found', `Product ${productId} not found`],
    [400, 'Bad Request', 'quantity: must be greater than or equal to 1'],
  ])('shows the problem detail on %i', async (status, title, detail) => {
    mockFetch({ 'POST /api/orders': problem(status, title, detail) })
    const onOrdered = vi.fn()
    render(<OrderForm productId={productId} onOrdered={onOrdered} />)

    await order('5')

    const alert = await screen.findByRole('alert')
    expect(alert).toHaveTextContent(`${title} (${status})`)
    expect(alert).toHaveTextContent(detail)
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
    expect(onOrdered).not.toHaveBeenCalled()
  })
})
