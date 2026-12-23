package be.superjoran.techstack.storefront.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import be.superjoran.techstack.api.ListProductsApi;
import be.superjoran.techstack.api.model.ListProductsItem;
import be.superjoran.techstack.api.model.ListProductsResponse;
import be.superjoran.techstack.storefront.internal.ProductDetails;
import be.superjoran.techstack.storefront.internal.ProductQueries;

@RestController
class ListProductsEndpoint implements ListProductsApi {

    private final ProductQueries products;

    ListProductsEndpoint(ProductQueries products) {
        this.products = products;
    }

    @Override
    public ResponseEntity<ListProductsResponse> listProducts() {
        var items = products.listProducts().stream().map(ListProductsEndpoint::toItem).toList();
        return ResponseEntity.ok(new ListProductsResponse(items));
    }

    private static ListProductsItem toItem(ProductDetails product) {
        return new ListProductsItem(product.id(), product.name(), product.price().doubleValue(), product.stock());
    }
}
