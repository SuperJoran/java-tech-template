import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { createProduct } from '../api'
import { ErrorMessage } from '../components/ErrorMessage'
import type { ProductDetailState } from './ProductDetailPage'

export function NewProductPage() {
  const navigate = useNavigate()
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [price, setPrice] = useState('')
  const [stock, setStock] = useState('0')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<unknown>()

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSubmitting(true)
    setError(undefined)
    try {
      const created = await createProduct({
        name: name.trim(),
        description: description.trim() || undefined,
        price: Number(price),
        stock: Number(stock),
      })
      // The detail page reads from the storefront, which has the product only once it has processed the
      // ProductCreated event: tell the page to wait for it instead of showing a 404 straight away.
      const state: ProductDetailState = { justCreated: true }
      await navigate(`/products/${created.id}`, { state })
    } catch (err) {
      setError(err)
      setSubmitting(false)
    }
  }

  return (
    <section>
      <p>
        <Link to="/products">← Back to products</Link>
      </p>
      <form className="card form-stacked" onSubmit={handleSubmit} aria-label="New product">
        <h1>New product</h1>
        <label>
          Name
          <input
            name="name"
            required
            maxLength={100}
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
        </label>
        <label>
          Description
          <textarea
            name="description"
            maxLength={1000}
            rows={3}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
        </label>
        <label>
          Price
          <input
            name="price"
            type="number"
            required
            min={0}
            step="0.01"
            value={price}
            onChange={(e) => setPrice(e.target.value)}
          />
        </label>
        <label>
          Stock
          <input
            name="stock"
            type="number"
            required
            min={0}
            step={1}
            value={stock}
            onChange={(e) => setStock(e.target.value)}
          />
        </label>
        <ErrorMessage error={error} />
        <div className="actions">
          <button type="submit" disabled={submitting}>
            {submitting ? 'Saving…' : 'Create product'}
          </button>
        </div>
      </form>
    </section>
  )
}
