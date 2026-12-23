import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it } from 'vitest'
import { App } from './App'
import { mockFetch, problem } from './test/mockFetch'

const id = '0b6f5a52-2f4e-4d8e-9a43-6a3c1f2b7e10'

function renderAt(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>,
  )
}

describe('App', () => {
  it('lists the products with their stock', async () => {
    mockFetch({
      'GET /api/products': {
        status: 200,
        body: { products: [{ id, name: 'Coffee mug', price: 12.5, stock: 7 }] },
      },
    })
    renderAt('/')

    const row = (await screen.findByRole('link', { name: 'Coffee mug' })).closest('tr')!
    expect(within(row).getByText('12.50')).toBeInTheDocument()
    expect(within(row).getByText('7')).toBeInTheDocument()
  })

  it('opens a product via a deep link and refreshes the stock after an order', async () => {
    let stock = 7
    mockFetch({
      [`GET /api/products/${id}`]: () => ({
        status: 200,
        body: { id, name: 'Coffee mug', description: 'Big', price: 12.5, stock },
      }),
      'POST /api/orders': () => {
        stock -= 2 // the backend lowers the stock asynchronously
        return { status: 201, body: { id: 'o-1', total: 25 } }
      },
    })
    renderAt(`/products/${id}`)

    expect(await screen.findByRole('heading', { name: 'Coffee mug' })).toBeInTheDocument()
    expect(screen.getByTestId('stock')).toHaveTextContent('7')

    const user = userEvent.setup()
    await user.clear(screen.getByLabelText('Quantity'))
    await user.type(screen.getByLabelText('Quantity'), '2')
    await user.click(screen.getByRole('button', { name: 'Place order' }))

    expect(await screen.findByRole('status')).toHaveTextContent('Order placed')
    await screen.findByText('5', { selector: '[data-testid="stock"]' }, { timeout: 2000 })
  })

  it('shows the problem detail for an unknown product at once', async () => {
    const { calls } = mockFetch({
      [`GET /api/products/${id}`]: problem(404, 'Not Found', `Product ${id} not found`),
    })
    renderAt(`/products/${id}`)

    expect(await screen.findByRole('alert')).toHaveTextContent(`Product ${id} not found`)
    expect(calls).toHaveLength(1) // a deep link is not retried
  })

  it('creates a product and waits on its detail page until the storefront has it', async () => {
    let gets = 0
    const { calls } = mockFetch({
      'POST /api/products': { status: 201, body: { id } },
      // The storefront only has the product once it has processed ProductCreated: 404 at first.
      [`GET /api/products/${id}`]: () =>
        ++gets < 3
          ? problem(404, 'Product not found', `Product ${id} does not exist`)
          : { status: 200, body: { id, name: 'Teapot', description: '', price: 30, stock: 3 } },
    })
    renderAt('/products/new')

    const user = userEvent.setup()
    await user.type(screen.getByLabelText('Name'), 'Teapot')
    await user.type(screen.getByLabelText('Price'), '30')
    await user.clear(screen.getByLabelText('Stock'))
    await user.type(screen.getByLabelText('Stock'), '3')
    await user.click(screen.getByRole('button', { name: 'Create product' }))

    expect(await screen.findByRole('heading', { name: 'Teapot' }, { timeout: 2000 })).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    expect(gets).toBe(3)
    expect(calls[0]).toEqual({
      method: 'POST',
      path: '/api/products',
      body: { name: 'Teapot', price: 30, stock: 3 },
    })
  })

  it('lists the orders', async () => {
    mockFetch({
      'GET /api/orders': {
        status: 200,
        body: {
          orders: [
            {
              id: 'o-1',
              productId: id,
              productName: 'Coffee mug',
              quantity: 2,
              total: 25,
              placedAt: '2026-12-22T10:15:00Z',
            },
          ],
        },
      },
    })
    renderAt('/orders')

    const row = (await screen.findByRole('link', { name: 'Coffee mug' })).closest('tr')!
    expect(within(row).getByText('2')).toBeInTheDocument()
    expect(within(row).getByText('25.00')).toBeInTheDocument()
  })
})
