package io.github.bellybelly21.urlshortener.service;

import io.github.bellybelly21.urlshortener.model.ClickEvent;
import io.github.bellybelly21.urlshortener.repository.ClickEventRepository;
import io.micrometer.observation.annotation.Observed;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {

    private final ClickEventRepository clickEventRepository;

    public AnalyticsService(ClickEventRepository clickEventRepository) {
        this.clickEventRepository = clickEventRepository;
    }

    @Async("analyticsExecutor")
    @Observed(name = "analytics.record.click") // Crea un Span propio en Grafana
    public void recordClick(String shortCode, String ipAddress, String userAgent) {
        ClickEvent event = new ClickEvent(shortCode, ipAddress, userAgent);
        clickEventRepository.save(event);
    }
}