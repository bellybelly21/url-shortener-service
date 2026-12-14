package io.github.bellybelly21.urlshortener.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "click_events")
public class ClickEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String shortCode;

    private String ipAddress;
    private String userAgent;
    private Instant clickedAt = Instant.now();

    protected ClickEvent() {}

    public ClickEvent(String shortCode, String ipAddress, String userAgent) {
        this.shortCode = shortCode;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }

    public Long getId() { return id; }
    public String getShortCode() { return shortCode; }
    public String getIpAddress() { return ipAddress; }
    public String getUserAgent() { return userAgent; }
    public Instant getClickedAt() { return clickedAt; }
}