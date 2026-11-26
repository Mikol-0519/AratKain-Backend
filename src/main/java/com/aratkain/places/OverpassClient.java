package com.aratkain.places;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Search OpenStreetMap through the public Overpass API. No key or billing is
 * involved; failures are handled by the service, which falls back to the local
 * catalogue so a slow Overpass instance cannot break search.
 */
@Component
public class OverpassClient {

    /** One real-world place as reported by OpenStreetMap. */
    public record Place(String osmId, String name, String type,
                        double latitude, double longitude,
                        String address, String city, String phone,
                        String description) {}

    private static final String AMENITIES =
            "^(restaurant|cafe|bar|pub|fast_food|ice_cream)$";

    private final OverpassProperties props;
    private final ObjectMapper mapper;
    private final RestClient client;

    public OverpassClient(OverpassProperties props, ObjectMapper mapper) {
        this.props  = props;
        this.mapper = mapper;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(props.getTimeoutSeconds() + 10L));
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public List<Place> search(String query, Double lat, Double lng,
                              double radiusKm, int maxResults, int timeoutSeconds) {
        String ql = buildQuery(query, lat, lng, radiusKm, maxResults, timeoutSeconds);
        if (ql == null) return List.of();

        // Public Overpass instances get busy. Try the primary, then a mirror;
        // both failures let the service fall back to the local catalogue.
        String json = fetch(props.getUrl(), ql);
        if (json == null) json = fetch(props.getFallbackUrl(), ql);
        if (json == null) throw new IllegalStateException("Overpass is unavailable");

        return parse(json);
    }

    private String fetch(String url, String ql) {
        try {
            String json = client.post()
                    .uri(url)
                    .header("User-Agent", "AratKain/1.0 (place search; contact: project owner)")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body("data=" + URLEncoder.encode(ql, StandardCharsets.UTF_8))
                    .retrieve()
                    .body(String.class);

            if (json == null || json.isBlank()) return null;
            JsonNode root = mapper.readTree(json);
            if (!root.path("elements").isArray()) return null;
            // Overpass sometimes answers HTTP 200 with a "runtime error" or
            // timeout remark. That is not a valid empty result.
            String remark = root.path("remark").asText("").toLowerCase(Locale.ROOT);
            if (remark.contains("runtime error") || remark.contains("timeout")) return null;
            return json;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Package-private so the query can be tested without calling Overpass.
     * Only letters, digits and spaces survive: the text is interpolated into
     * a regular expression, so regex metacharacters must not reach it.
     */
    static String buildQuery(String query, Double lat, Double lng,
                             double radiusKm, int maxResults, int timeoutSeconds) {
        String safe = query == null ? "" : query
                .replaceAll("[^\\p{L}\\p{N} ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (safe.isEmpty()) return null;
        if (safe.length() > 60) safe = safe.substring(0, 60).trim();

        String namePattern = String.join(".*", safe.split(" "));
        String around = (lat != null && lng != null)
                ? String.format(Locale.ROOT, "(around:%d,%.6f,%.6f)",
                        Math.max(1, Math.round(radiusKm * 1000)), lat, lng)
                : "";

        return String.format(Locale.ROOT,
                "[out:json][timeout:%d];(nwr[\"amenity\"~\"%s\"][\"name\"~\"%s\",i]%s;);out center %d;",
                Math.max(5, timeoutSeconds), AMENITIES, namePattern, around,
                Math.max(1, maxResults));
    }

    /** Parse an Overpass JSON response into places the service can persist. */
    List<Place> parse(String json) {
        List<Place> places = new ArrayList<>();
        JsonNode root;
        try {
            root = mapper.readTree(json);
        } catch (Exception e) {
            return places;
        }

        for (JsonNode el : root.path("elements")) {
            String name  = firstText(el, "name", "name:en");
            Double lat   = number(el.path("lat"));
            Double lng   = number(el.path("lon"));
            if (lat == null || lng == null) {
                lat = number(el.path("center").path("lat"));
                lng = number(el.path("center").path("lon"));
            }
            // No name or no coordinates means no pin can be shown - skip it.
            if (name == null || lat == null || lng == null) continue;

            String street = text(el, "addr:street");
            String house  = text(el, "addr:housenumber");
            String address = (street == null ? "" : street)
                    + (house == null ? "" : " " + house);

            places.add(new Place(
                    el.path("type").asText("node") + "/" + el.path("id").asText(),
                    name, typeOf(text(el, "amenity")), lat, lng,
                    address.isBlank() ? null : address.trim(),
                    firstText(el, "addr:city", "addr:town", "addr:village"),
                    firstText(el, "phone", "contact:phone"),
                    firstText(el, "description", "cuisine")));
        }
        return places;
    }

    private static String typeOf(String amenity) {
        if (amenity == null) return "unknown";
        return switch (amenity.toLowerCase(Locale.ROOT)) {
            case "cafe", "ice_cream"        -> "cafe";
            case "bar", "pub"               -> "bar";
            case "restaurant", "fast_food"  -> "restaurant";
            default                         -> "unknown";
        };
    }

    private static String text(JsonNode el, String key) {
        JsonNode tags = el.path("tags");
        return tags.hasNonNull(key) ? tags.get(key).asText() : null;
    }

    private static String firstText(JsonNode el, String... keys) {
        for (String key : keys) {
            String value = text(el, key);
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    private static Double number(JsonNode node) {
        return node.isNumber() ? node.asDouble() : null;
    }
}
