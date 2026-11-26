package com.aratkain.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

public class EstablishmentDtos {

    /** Default search radius in kilometres when the client does not send one. */
    public static final double DEFAULT_RADIUS_KM = 10.0;

    /** Default maximum number of results when the client does not send one. */
    public static final int DEFAULT_LIMIT = 50;

    // ── Establishment response (for map pins + list) ──────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class EstablishmentResponse {
        private Long    establishmentId;
        private String  name;
        private String  description;

        /**
         * The venue type. Free text in the database, so it can be null or a
         * value the UI does not know - clients must handle that rather than
         * assuming "cafe".
         */
        private String  estabType;

        private String  phone;
        private String  address;
        private String  city;
        private Double  latitude;
        private Double  longitude;
        private Double  averageRating;
        private Integer reviewCount;

        /**
         * Open / closed / unknown. A nullable boolean on purpose: nothing in
         * the system computes opening hours, so "unknown" is a real state and
         * must not be collapsed into "open".
         */
        private Boolean isOpen;

        private Double  distanceKm;    // only set for nearby searches

        // ── NEW: cover photo URL ──────────────────────────────
        // Null when not yet uploaded. Android side checks for null
        // and hides the ImageView gracefully when absent.
        private String  photoUrl;
    }

    // ── Nearby search request ─────────────────────────────────
    @Data
    public static class NearbyRequest {

        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0",  message = "Invalid latitude")
        @DecimalMax(value = "90.0",   message = "Invalid latitude")
        private Double latitude;

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Invalid longitude")
        @DecimalMax(value = "180.0",  message = "Invalid longitude")
        private Double longitude;

        // Default search radius in km.
        private Double  radiusKm = DEFAULT_RADIUS_KM;

        // Optional filter: cafe | restaurant | bar
        private String  type;

        // Max results
        private Integer limit    = DEFAULT_LIMIT;
    }
}
