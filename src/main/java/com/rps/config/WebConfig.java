package com.rps.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS (Cross-Origin Resource Sharing) configuration.
 *
 * Security notes:
 *  - Only the React dev server origin (localhost:5173) is whitelisted.
 *    In production, replace with your actual deployed frontend URL.
 *  - Allowed methods are explicitly enumerated — no wildcard.
 *  - Credentials are disabled (no cookies/sessions crossing origins).
 *  - Max age of 1 hour reduces preflight request overhead.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** Origins allowed to call our API. Comma-separate for multiple. */
    private static final String[] ALLOWED_ORIGINS = {
            "http://localhost:5173",        // Vite dev server (local)
            "http://localhost:3000",        // Create-React-App fallback
            "http://192.168.0.214:5173"    // Vite dev server (LAN access)
    };

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(ALLOWED_ORIGINS)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "Authorization")
                .allowCredentials(false)
                .maxAge(3600); // Cache preflight response for 1 hour
    }
}
