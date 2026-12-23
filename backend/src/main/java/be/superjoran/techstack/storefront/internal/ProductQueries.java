package be.superjoran.techstack.storefront.internal;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Queries on the products read model: read-only, returns records built inside the transaction. Eventually
 * consistent: a product created a moment ago may not be here yet (404), and the stock lags shortly behind orders.
 */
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
