import { client, unwrap, type Schemas } from '../client'

export type CreateProductRequest = Schemas['CreateProductRequest']
export type CreateProductResponse = Schemas['CreateProductResponse']

/** POST /api/products (CreateProduct) */
export async function createProduct(
  request: CreateProductRequest,
): Promise<CreateProductResponse> {
  return unwrap(await client.POST('/api/products', { body: request }))
}
