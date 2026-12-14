package io.github.bellybelly21.urlshortener.service;

import io.github.bellybelly21.urlshortener.model.UrlMapping;
import io.github.bellybelly21.urlshortener.repository.UrlMappingRepository;
import io.github.bellybelly21.urlshortener.util.Base62Encoder;
import io.github.bellybelly21.urlshortener.util.UrlValidator;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.annotation.Observed;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Service
public class UrlShortenerService {

    private static final String CACHE_PREFIX = "url:";
    private static final Duration CACHE_TTL = Duration.ofHours(24);

    private final UrlMappingRepository repository;
    private final StringRedisTemplate redisTemplate;
    private final Base62Encoder encoder;
    private final UrlValidator validator;
    private final Counter cacheHitCounter;
    private final Counter cacheMissCounter;

    public UrlShortenerService(
            UrlMappingRepository repository,
            StringRedisTemplate redisTemplate,
            Base62Encoder encoder,
            UrlValidator validator,
            MeterRegistry meterRegistry) {
        this.repository = repository;
        this.redisTemplate = redisTemplate;
        this.encoder = encoder;
        this.validator = validator;
        // Métricas personalizadas para graficar en Grafana
        this.cacheHitCounter = Counter.builder("shortener.cache.hits").register(meterRegistry);
        this.cacheMissCounter = Counter.builder("shortener.cache.misses").register(meterRegistry);
    }

    @Transactional
    @Observed(name = "shortener.create")
    public String shortenUrl(String originalUrl) {
        validator.validate(originalUrl);

        // 1. Guardamos primero para obtener el ID autoincremental
        UrlMapping saved = repository.save(new UrlMapping(originalUrl.trim()));
        // 2. Codificamos el ID en Base62
        String shortCode = encoder.encode(saved.getId());
        saved.setShortCode(shortCode);
        repository.save(saved);

        // 3. Precargamos en Redis (Write-Through) con TTL de 24h
        redisTemplate.opsForValue().set(CACHE_PREFIX + shortCode, saved.getOriginalUrl(), CACHE_TTL);
        return shortCode;
    }

    @Observed(name = "shortener.resolve")
    public String resolveUrl(String shortCode) {
        String cacheKey = CACHE_PREFIX + shortCode;

        // 1. Intentar leer desde Redis (Cache Hit)
        String cachedUrl = redisTemplate.opsForValue().get(cacheKey);
        if (cachedUrl != null) {
            cacheHitCounter.increment();
            return cachedUrl;
        }

        // 2. Si no está en Redis (Cache Miss), buscar en BD
        cacheMissCounter.increment();
        UrlMapping mapping = repository.findByShortCode(shortCode)
                .orElseThrow(() -> new IllegalArgumentException("Código corto no encontrado: " + shortCode));

        // 3. Guardar en Redis para futuras peticiones
        redisTemplate.opsForValue().set(cacheKey, mapping.getOriginalUrl(), CACHE_TTL);
        return mapping.getOriginalUrl();
    }
}