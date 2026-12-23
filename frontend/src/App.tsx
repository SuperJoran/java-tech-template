import { Navigate, NavLink, Route, Routes } from 'react-router'
import { NewProductPage } from './pages/NewProductPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { OrdersPage } from './pages/OrdersPage'
import { ProductDetailPage } from './pages/ProductDetailPage'
import { ProductsPage } from './pages/ProductsPage'

/** Routes only; the router itself is provided by main.tsx (BrowserRouter) or tests (MemoryRouter). */
export function App() {
  return (
    <>
      <nav className="topbar">
        <span className="brand">Java Tech Stack</span>
        <NavLink to="/products" end>
          Products
        </NavLink>
        <NavLink to="/orders">Orders</NavLink>
      </nav>
      <main>
        <Routes>
          <Route path="/" element={<Navigate to="/products" replace />} />
          <Route path="/products" element={<ProductsPage />} />
          <Route path="/products/new" element={<NewProductPage />} />
          <Route path="/products/:productId" element={<ProductDetailPage />} />
          <Route path="/orders" element={<OrdersPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </main>
    </>
  )
}
