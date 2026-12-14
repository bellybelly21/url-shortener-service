package io.github.bellybelly21.urlshortener.controller;

import io.github.bellybelly21.urlshortener.service.AnalyticsService;
import io.github.bellybelly21.urlshortener.service.UrlShortenerService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;

@RestController
public class UrlShortenerController {

    private final UrlShortenerService shortenerService;
    private final AnalyticsService analyticsService;

    public UrlShortenerController(UrlShortenerService shortenerService, AnalyticsService analyticsService) {
        this.shortenerService = shortenerService;
        this.analyticsService = analyticsService;
    }

    @PostMapping("/api/v1/shorten")
    public ResponseEntity<Map<String, String>> shorten(@RequestBody Map<String, String> request) {
        String shortCode = shortenerService.shortenUrl(request.get("url"));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("shortCode", shortCode));
    }

    @GetMapping("/{shortCode:[a-zA-Z0-9]+}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode, HttpServletRequest request) {
        String originalUrl = shortenerService.resolveUrl(shortCode);

        analyticsService.recordClick(
                shortCode,
                request.getRemoteAddr(),
                request.getHeader(HttpHeaders.USER_AGENT)
        );

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(originalUrl))
                .build();
    }

}