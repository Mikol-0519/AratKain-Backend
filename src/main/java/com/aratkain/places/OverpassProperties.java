package com.aratkain.places;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Settings for the free OpenStreetMap place search.
 *
 * No API key is involved. Set PLACES_OVERPASS_ENABLED=false to stop calling
 * Overpass and search the local catalogue only.
 */
@Data
@Component
@ConfigurationProperties(prefix = "places.overpass")
public class OverpassProperties {

    private boolean enabled = true;
    private String url = "https://overpass-api.de/api/interpreter";
    private String fallbackUrl = "https://overpass.kumi.systems/api/interpreter";
    private double radiusKm = 10.0;
    private int maxResults = 25;
    private int timeoutSeconds = 20;
}
