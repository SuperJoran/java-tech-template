import { client, unwrap, type Schemas } from '../client'

export type GetProductResponse = Schemas['GetProductResponse']

/** GET /api/products/{productId} (GetProduct) */
export async function getProduct(productId: string): Promise<GetProductResponse> {
  return unwrap(
    await client.GET('/api/products/{productId}', { params: { path: { productId } } }),
  )
}
