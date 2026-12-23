package be.superjoran.techstack.storefront.internal;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Queries on the orders read model: read-only, returns records built inside the transaction, newest first.
 */
@Service
@Transactional(readOnly = true)
public class OrderQueries {

    private final OrderViewRepository orders;

    OrderQueries(OrderViewRepository orders) {
        this.orders = orders;
    }

    public List<OrderDetails> listOrders() {
        return orders.findAll(Sort.by(Sort.Direction.DESC, "placedAt")).stream()
                .map(OrderView::toDetails)
                .toList();
    }
}
