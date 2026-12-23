import { client, unwrap, type Schemas } from '../client'

export type ListProductsItem = Schemas['ListProductsItem']

/** GET /api/products (ListProducts) */
export async function listProducts(): Promise<ListProductsItem[]> {
  const response = unwrap(await client.GET('/api/products'))
  return response.products
}
