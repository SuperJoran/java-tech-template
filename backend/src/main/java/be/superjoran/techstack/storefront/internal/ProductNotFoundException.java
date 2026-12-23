package be.superjoran.techstack.storefront.internal;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * Rendered by Spring MVC as an RFC 9457 {@code application/problem+json} 404 response.
 */
public class ProductNotFoundException extends ErrorResponseException {

    public ProductNotFoundException(UUID productId) {
        super(HttpStatus.NOT_FOUND, problem(productId), null);
    }

    private static ProblemDetail problem(UUID productId) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, "Product %s does not exist".formatted(productId));
        problem.setTitle("Product not found");
        return problem;
    }
}
