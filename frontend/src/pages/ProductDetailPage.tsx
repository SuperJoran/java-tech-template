import { useCallback, useEffect, useRef } from 'react'
import { Link, useLocation, useParams } from 'react-router'
import { getProduct, retryWhileNotFound, useAsync, type RetryOptions } from '../api'
import { ErrorMessage } from '../components/ErrorMessage'
import { OrderForm } from '../components/OrderForm'
import { formatPrice } from '../format'

/** The storefront updates the stock asynchronously (StockChanged event), so re-fetch shortly after an order. */
export const STOCK_REFRESH_DELAY_MS = 500

/**
 * Right after CreateProduct the storefront may not have the product yet (it arrives through the ProductCreated
 * event), so a 404 is retried for a few seconds. Deep links and unknown ids still get their 404 at once.
 */
const NEW_PRODUCT_RETRY: RetryOptions = { attempts: 10, delayMs: 300 }

/** Navigation state for this page; NewProductPage sets `justCreated`. */
export interface ProductDetailState {
  justCreated?: boolean
}

export function ProductDetailPage() {
  const { productId = '' } = useParams()
  const justCreated = (useLocation().state as ProductDetailState | null)?.justCreated === true
  const load = useCallback(
    () =>
      justCreated
        ? retryWhileNotFound(() => getProduct(productId), NEW_PRODUCT_RETRY)
        : getProduct(productId),
    [productId, justCreated],
  )
  const { data: product, error, loading, reload } = useAsync(load)
  const refreshTimer = useRef<ReturnType<typeof setTimeout>>(undefined)

  useEffect(() => () => clearTimeout(refreshTimer.current), [])

  const handleOrdered = useCallback(() => {
    clearTimeout(refreshTimer.current)
    refreshTimer.current = setTimeout(reload, STOCK_REFRESH_DELAY_MS)
  }, [reload])

  return (
    <section>
      <p>
        <Link to="/products">← Back to products</Link>
      </p>
      <ErrorMessage error={error} />
      {loading && !product && <p>Loading…</p>}
      {product && (
        <>
          <article className="card">
            <h1>{product.name}</h1>
            {product.description && <p>{product.description}</p>}
            <dl className="facts">
              <dt>Price</dt>
              <dd>{formatPrice(product.price)}</dd>
              <dt>Stock</dt>
              <dd data-testid="stock">{product.stock}</dd>
            </dl>
          </article>
          <OrderForm productId={product.id} onOrdered={handleOrdered} />
        </>
      )}
    </section>
  )
}
