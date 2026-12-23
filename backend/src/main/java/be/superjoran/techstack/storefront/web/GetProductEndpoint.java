package be.superjoran.techstack.storefront.web;

import java.util.Objects;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import be.superjoran.techstack.api.GetProductApi;
import be.superjoran.techstack.api.model.GetProductResponse;
import be.superjoran.techstack.storefront.internal.ProductQueries;

@RestController
class GetProductEndpoint implements GetProductApi {

    private final ProductQueries products;

    GetProductEndpoint(ProductQueries products) {
        this.products = products;
    }

    @Override
    public ResponseEntity<GetProductResponse> getProduct(UUID productId) {
        var product = products.getProduct(productId);
        return ResponseEntity.ok(new GetProductResponse(
                product.id(),
                product.name(),
                Objects.requireNonNullElse(product.description(), ""),
                product.price().doubleValue(),
                product.stock()));
    }
}
