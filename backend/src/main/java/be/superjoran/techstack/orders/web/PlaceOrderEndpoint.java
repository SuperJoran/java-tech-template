package be.superjoran.techstack.orders.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import be.superjoran.techstack.api.PlaceOrderApi;
import be.superjoran.techstack.api.model.PlaceOrderRequest;
import be.superjoran.techstack.api.model.PlaceOrderResponse;
import be.superjoran.techstack.orders.internal.PlaceOrderCommand;
import be.superjoran.techstack.orders.internal.PlaceOrderHandler;

@RestController
class PlaceOrderEndpoint implements PlaceOrderApi {

    private final PlaceOrderHandler placeOrder;

    PlaceOrderEndpoint(PlaceOrderHandler placeOrder) {
        this.placeOrder = placeOrder;
    }

    @Override
    public ResponseEntity<PlaceOrderResponse> placeOrder(PlaceOrderRequest request) {
        var order = placeOrder.handle(new PlaceOrderCommand(request.getProductId(), request.getQuantity()));
        return ResponseEntity.status(201)
                .body(new PlaceOrderResponse(order.orderId(), order.total().doubleValue()));
    }
}
