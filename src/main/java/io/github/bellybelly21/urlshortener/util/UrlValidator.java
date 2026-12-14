package io.github.bellybelly21.urlshortener.util;

import org.springframework.stereotype.Component;
import java.net.URI;
import java.util.Set;

@Component
public class UrlValidator {

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");

    public void validate(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("La URL no puede estar vacía");
        }
        try {
            URI uri = URI.create(rawUrl.trim());
            String scheme = uri.getScheme();
            if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase())) {
                throw new IllegalArgumentException("Solo se permiten esquemas http y https");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new IllegalArgumentException("La URL debe contener un host válido");
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Formato de URL inválido: " + e.getMessage(), e);
        }
    }
}