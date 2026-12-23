package be.superjoran.techstack.orders.internal;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * Not enough stock to fulfil the order: RFC 9457 problem, 409.
 */
public class InsufficientStockException extends ErrorResponseException {

    public InsufficientStockException(UUID productId, int requested, int available) {
        super(HttpStatus.CONFLICT, problem(productId, requested, available), null);
    }

    private static ProblemDetail problem(UUID productId, int requested, int available) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Requested %d of product %s but only %d in stock".formatted(requested, productId, available));
        problem.setTitle("Insufficient stock");
        return problem;
    }
}
