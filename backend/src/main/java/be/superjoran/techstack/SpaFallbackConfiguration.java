package be.superjoran.techstack;

import java.io.IOException;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serves the Vite build from {@code classpath:/static} and falls back to {@code index.html}
 * for client-side routes (GET, no file extension, not under {@code /api} or {@code /actuator}).
 * <p>
 * Resource handlers have the lowest priority, so controllers and actuator endpoints always win.
 */
@Configuration(proxyBeanMethods = false)
class SpaFallbackConfiguration implements WebMvcConfigurer {

    private static final String STATIC_LOCATION = "classpath:/static/";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations(STATIC_LOCATION)
                .resourceChain(true)
                .addResolver(new SpaFallbackResourceResolver());
    }

    static final class SpaFallbackResourceResolver extends PathResourceResolver {

        private final Resource index = new ClassPathResource("static/index.html");

        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            Resource resource = super.getResource(resourcePath, location);
            if (resource != null) {
                return resource;
            }
            return isClientRoute(resourcePath) && index.exists() ? index : null;
        }

        static boolean isClientRoute(String path) {
            if (path.startsWith("api/") || path.equals("api")
                    || path.startsWith("actuator/") || path.equals("actuator")) {
                return false;
            }
            String lastSegment = path.substring(path.lastIndexOf('/') + 1);
            return !lastSegment.contains(".");
        }
    }
}
