package be.superjoran.techstack.orders.internal;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * The ordered product is not (yet) known to the orders module (its {@code ProductCreated} may still be on its way):
 * RFC 9457 problem, 404.
 */
public class UnknownProductException extends ErrorResponseException {

    public UnknownProductException(UUID productId) {
        super(HttpStatus.NOT_FOUND, problem(productId), null);
    }

    private static ProblemDetail problem(UUID productId) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, "Product %s does not exist".formatted(productId));
        problem.setTitle("Product not found");
        return problem;
    }
}
