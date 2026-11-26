package com.aratkain.service;

/**
 * The establishment type vocabulary.
 *
 * The type is stored as free text in Postgres, so the set of known types used
 * to live in three different places: a comment in the DTO, a literal in the
 * repository query and a literal in the web/Android clients. This is the one
 * place that knows which values are valid.
 */
public final class EstablishmentTypes {

    public static final String CAFE       = "cafe";
    public static final String RESTAURANT = "restaurant";
    public static final String BAR        = "bar";

    private EstablishmentTypes() {}

    /**
     * Normalise a requested type filter.
     *
     * @return the canonical lowercase type, or {@code null} when the value is
     *         blank or not a known type.
     */
    public static String normalize(String type) {
        if (type == null) return null;
        String trimmed = type.trim().toLowerCase();
        switch (trimmed) {
            case CAFE:
            case RESTAURANT:
            case BAR:
                return trimmed;
            default:
                return null;
        }
    }
}
