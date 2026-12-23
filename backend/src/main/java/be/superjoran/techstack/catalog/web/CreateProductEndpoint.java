package be.superjoran.techstack.catalog.web;

import java.math.BigDecimal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import be.superjoran.techstack.api.CreateProductApi;
import be.superjoran.techstack.api.GetProductApi;
import be.superjoran.techstack.api.model.CreateProductRequest;
import be.superjoran.techstack.api.model.CreateProductResponse;
import be.superjoran.techstack.catalog.internal.CreateProductCommand;
import be.superjoran.techstack.catalog.internal.CreateProductHandler;

@RestController
class CreateProductEndpoint implements CreateProductApi {

    private final CreateProductHandler createProduct;

    CreateProductEndpoint(CreateProductHandler createProduct) {
        this.createProduct = createProduct;
    }

    @Override
    public ResponseEntity<CreateProductResponse> createProduct(CreateProductRequest request) {
        var productId = createProduct.handle(new CreateProductCommand(
                request.getName(),
                request.getDescription(),
                BigDecimal.valueOf(request.getPrice()),
                request.getStock()));
        var location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(GetProductApi.PATH_GET_PRODUCT)
                .buildAndExpand(productId)
                .toUri();
        return ResponseEntity.created(location).body(new CreateProductResponse(productId));
    }
}
