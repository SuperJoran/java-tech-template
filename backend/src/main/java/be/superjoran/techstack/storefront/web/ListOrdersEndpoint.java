package be.superjoran.techstack.storefront.web;

import java.time.ZoneOffset;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import be.superjoran.techstack.api.ListOrdersApi;
import be.superjoran.techstack.api.model.ListOrdersItem;
import be.superjoran.techstack.api.model.ListOrdersResponse;
import be.superjoran.techstack.storefront.internal.OrderDetails;
import be.superjoran.techstack.storefront.internal.OrderQueries;

@RestController
class ListOrdersEndpoint implements ListOrdersApi {

    private final OrderQueries orders;

    ListOrdersEndpoint(OrderQueries orders) {
        this.orders = orders;
    }

    @Override
    public ResponseEntity<ListOrdersResponse> listOrders() {
        var items = orders.listOrders().stream().map(ListOrdersEndpoint::toItem).toList();
        return ResponseEntity.ok(new ListOrdersResponse(items));
    }

    private static ListOrdersItem toItem(OrderDetails order) {
        return new ListOrdersItem(
                order.id(),
                order.productId(),
                order.productName(),
                order.quantity(),
                order.total().doubleValue(),
                order.placedAt().atOffset(ZoneOffset.UTC));
    }
}
