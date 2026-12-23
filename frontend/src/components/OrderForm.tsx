import { useState, type FormEvent } from 'react'
import { placeOrder, type PlaceOrderResponse } from '../api'
import { formatPrice } from '../format'
import { ErrorMessage } from './ErrorMessage'

interface OrderFormProps {
  productId: string
  /** Called after a successful order, e.g. to refresh the stock. */
  onOrdered?: (order: PlaceOrderResponse) => void
}

export function OrderForm({ productId, onOrdered }: OrderFormProps) {
  const [quantity, setQuantity] = useState('1')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<unknown>()
  const [order, setOrder] = useState<PlaceOrderResponse>()

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSubmitting(true)
    setError(undefined)
    setOrder(undefined)
    try {
      const placed = await placeOrder({ productId, quantity: Number(quantity) })
      setOrder(placed)
      onOrdered?.(placed)
    } catch (err) {
      setError(err)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form className="card form-inline" onSubmit={handleSubmit} aria-label="Place order">
      <h2>Order</h2>
      <label>
        Quantity
        <input
          type="number"
          name="quantity"
          min={1}
          step={1}
          required
          value={quantity}
          onChange={(e) => setQuantity(e.target.value)}
        />
      </label>
      <button type="submit" disabled={submitting}>
        {submitting ? 'Ordering…' : 'Place order'}
      </button>
      {order && (
        <div role="status" className="alert alert-success">
          Order placed. Total: {formatPrice(order.total)}
        </div>
      )}
      <ErrorMessage error={error} />
    </form>
  )
}
