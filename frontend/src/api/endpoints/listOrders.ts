import { client, unwrap, type Schemas } from '../client'

export type ListOrdersItem = Schemas['ListOrdersItem']

/** GET /api/orders (ListOrders) */
export async function listOrders(): Promise<ListOrdersItem[]> {
  const response = unwrap(await client.GET('/api/orders'))
  return response.orders
}
