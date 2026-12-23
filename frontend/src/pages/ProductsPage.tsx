import { Link } from 'react-router'
import { listProducts, useAsync } from '../api'
import { ErrorMessage } from '../components/ErrorMessage'
import { formatPrice } from '../format'

export function ProductsPage() {
  const { data: products, error, loading, reload } = useAsync(listProducts)

  return (
    <section>
      <header className="page-header">
        <h1>Products</h1>
        <div className="actions">
          <button type="button" className="secondary" onClick={reload} disabled={loading}>
            Refresh
          </button>
          <Link className="button" to="/products/new">
            New product
          </Link>
        </div>
      </header>

      <ErrorMessage error={error} />
      {loading && !products && <p>Loading…</p>}
      {products && products.length === 0 && <p>No products yet.</p>}
      {products && products.length > 0 && (
        <table>
          <thead>
            <tr>
              <th>Name</th>
              <th className="num">Price</th>
              <th className="num">Stock</th>
            </tr>
          </thead>
          <tbody>
            {products.map((product) => (
              <tr key={product.id}>
                <td>
                  <Link to={`/products/${product.id}`}>{product.name}</Link>
                </td>
                <td className="num">{formatPrice(product.price)}</td>
                <td className={product.stock === 0 ? 'num out-of-stock' : 'num'}>
                  {product.stock}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  )
}
