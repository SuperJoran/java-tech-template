package be.superjoran.techstack;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves the shared contract (copied from {@code ../api/openapi.yaml} at build time) as
 * {@code application/yaml}; the static resource handler would fall back to application/octet-stream.
 */
@RestController
class OpenApiSpecController {

    private static final Resource SPEC = new ClassPathResource("static/openapi.yaml");

    @GetMapping(path = "/openapi.yaml", produces = "application/yaml")
    ResponseEntity<Resource> openApiSpec() {
        return ResponseEntity.ok().cacheControl(CacheControl.noCache()).body(SPEC);
    }
}
