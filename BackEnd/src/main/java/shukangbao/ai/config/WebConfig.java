package shukangbao.ai.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import shukangbao.ai.auth.AuthInterceptor;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    @Value("${storage.base-path:}")
    private String storagePath;

    @Value("${app.cors.allowed-origin-patterns:http://localhost:*,http://127.0.0.1:*,http://10.0.2.2:*}")
    private String corsAllowedOriginPatterns;

    public WebConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path storageDirectory;
        if (storagePath == null || storagePath.trim().isEmpty()) {
            storageDirectory = Paths.get(System.getProperty("user.dir"), "data", "storage");
        } else {
            storageDirectory = Paths.get(storagePath);
        }

        String actualStoragePath = storageDirectory.toAbsolutePath().normalize().toUri().toString();
        if (!actualStoragePath.endsWith("/")) {
            actualStoragePath = actualStoragePath + "/";
        }

        registry.addResourceHandler("/storage/**")
                .addResourceLocations(actualStoragePath)
                .setCachePeriod(3600);

        Path chatFileDirectory;
        if (storagePath == null || storagePath.trim().isEmpty()) {
            chatFileDirectory = Paths.get(System.getProperty("user.dir"), "data", "chat-files");
        } else {
            chatFileDirectory = Paths.get(storagePath, "chat-files");
        }

        String actualChatFilePath = chatFileDirectory.toAbsolutePath().normalize().toUri().toString();
        if (!actualChatFilePath.endsWith("/")) {
            actualChatFilePath = actualChatFilePath + "/";
        }

        registry.addResourceHandler("/chat-files/**")
                .addResourceLocations(actualChatFilePath)
                .setCachePeriod(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns(
                        "/api/chat/**",
                        "/api/members/**",
                        "/api/upload/**",
                        "/api/metrics/**",
                        "/api/health/**"
                );
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] allowedPatterns = corsAllowedOriginPatterns == null
                ? new String[0]
                : Arrays.stream(corsAllowedOriginPatterns.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toArray(String[]::new);

        registry.addMapping("/api/**")
                .allowedOriginPatterns(allowedPatterns)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type", "Accept", "X-Requested-With")
                .exposedHeaders(SecurityHeadersFilter.REQUEST_ID_HEADER)
                .maxAge(3600);

        registry.addMapping("/storage/**")
                .allowedOriginPatterns(allowedPatterns)
                .allowedMethods("GET", "OPTIONS")
                .allowedHeaders("Accept", "Range")
                .exposedHeaders(SecurityHeadersFilter.REQUEST_ID_HEADER)
                .maxAge(3600);

        registry.addMapping("/chat-files/**")
                .allowedOriginPatterns(allowedPatterns)
                .allowedMethods("GET", "OPTIONS")
                .allowedHeaders("Accept", "Range")
                .exposedHeaders(SecurityHeadersFilter.REQUEST_ID_HEADER)
                .maxAge(3600);
    }
}
