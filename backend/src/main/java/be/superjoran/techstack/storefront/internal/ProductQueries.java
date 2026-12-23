package be.superjoran.techstack.storefront.internal;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductQueries {

    private final ProductViewRepository products;

    ProductQueries(ProductViewRepository products) {
        this.products = products;
    }

    public List<ProductDetails> listProducts() {
        return products.findAll(Sort.by("name")).stream().map(ProductView::toDetails).toList();
    }

    public ProductDetails getProduct(UUID productId) {
        return products.findById(productId)
                .map(ProductView::toDetails)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }
}
