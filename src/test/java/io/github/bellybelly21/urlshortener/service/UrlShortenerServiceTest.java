package io.github.bellybelly21.urlshortener.service;

import io.github.bellybelly21.urlshortener.model.UrlMapping;
import io.github.bellybelly21.urlshortener.repository.UrlMappingRepository;
import io.github.bellybelly21.urlshortener.util.Base62Encoder;
import io.github.bellybelly21.urlshortener.util.UrlValidator;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UrlShortenerServiceTest {

    @Mock private UrlMappingRepository repository;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> valueOps;

    private UrlShortenerService service;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        service = new UrlShortenerService(
                repository, redisTemplate, new Base62Encoder(), new UrlValidator(), new SimpleMeterRegistry()
        );
    }

    @Test
    void shouldReturnUrlFromRedisOnCacheHit() {
        when(valueOps.get("url:1")).thenReturn("https://spring.io");

        String result = service.resolveUrl("1");

        assertEquals("https://spring.io", result);
        verify(repository, never()).findByShortCode(anyString());
    }

    @Test
    void shouldQueryDatabaseAndPopulateRedisOnCacheMiss() {
        when(valueOps.get("url:2")).thenReturn(null);
        when(repository.findByShortCode("2")).thenReturn(Optional.of(new UrlMapping("https://grafana.com")));

        String result = service.resolveUrl("2");

        assertEquals("https://grafana.com", result);
        verify(repository, times(1)).findByShortCode("2");
        verify(valueOps, times(1)).set(eq("url:2"), eq("https://grafana.com"), any(Duration.class));
    }
}