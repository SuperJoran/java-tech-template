import { client, unwrap, type Schemas } from '../client'

export type PlaceOrderRequest = Schemas['PlaceOrderRequest']
export type PlaceOrderResponse = Schemas['PlaceOrderResponse']

/** POST /api/orders (PlaceOrder). Throws an ApiError on 400, 404 and 409 (not enough stock). */
export async function placeOrder(request: PlaceOrderRequest): Promise<PlaceOrderResponse> {
  return unwrap(await client.POST('/api/orders', { body: request }))
}
