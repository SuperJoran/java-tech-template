import { Link } from 'react-router'
import { listOrders, useAsync } from '../api'
import { ErrorMessage } from '../components/ErrorMessage'
import { formatDateTime, formatPrice } from '../format'

export function OrdersPage() {
  const { data: orders, error, loading, reload } = useAsync(listOrders)

  return (
    <section>
      <header className="page-header">
        <h1>Orders</h1>
        <div className="actions">
          <button type="button" className="secondary" onClick={reload} disabled={loading}>
            Refresh
          </button>
        </div>
      </header>

      <ErrorMessage error={error} />
      {loading && !orders && <p>Loading…</p>}
      {orders && orders.length === 0 && <p>No orders yet.</p>}
      {orders && orders.length > 0 && (
        <table>
          <thead>
            <tr>
              <th>Placed at</th>
              <th>Product</th>
              <th className="num">Quantity</th>
              <th className="num">Total</th>
            </tr>
          </thead>
          <tbody>
            {orders.map((order) => (
              <tr key={order.id}>
                <td>{formatDateTime(order.placedAt)}</td>
                <td>
                  <Link to={`/products/${order.productId}`}>{order.productName}</Link>
                </td>
                <td className="num">{order.quantity}</td>
                <td className="num">{formatPrice(order.total)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  )
}
