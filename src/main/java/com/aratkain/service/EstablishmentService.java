package com.aratkain.service;

import com.aratkain.dto.EstablishmentDtos.*;
import com.aratkain.entity.Establishment;
import com.aratkain.entity.Location;
import com.aratkain.exception.ApiException.*;
import com.aratkain.places.OverpassClient;
import com.aratkain.places.OverpassClient.Place;
import com.aratkain.places.OverpassProperties;
import com.aratkain.repository.EstablishmentRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static com.aratkain.dto.EstablishmentDtos.DEFAULT_LIMIT;
import static com.aratkain.dto.EstablishmentDtos.DEFAULT_RADIUS_KM;

@Service
@RequiredArgsConstructor
public class EstablishmentService {

    private static final Logger log = LoggerFactory.getLogger(EstablishmentService.class);

    private final EstablishmentRepository repo;
    private final OverpassClient overpassClient;
    private final OverpassProperties overpassProps;

    // ── Get all establishments ────────────────────────────────
    public List<EstablishmentResponse> getAll() {
        return sortForDisplay(repo.findAll())
                .stream()
                .map(e -> toResponse(e, null))
                .collect(Collectors.toList());
    }

    // ── Find nearby by GPS ────────────────────────────────────
    public List<EstablishmentResponse> findNearby(NearbyRequest req) {
        double lat    = req.getLatitude();
        double lng    = req.getLongitude();
        double radius = req.getRadiusKm() != null
                ? req.getRadiusKm() : DEFAULT_RADIUS_KM;
        int    limit  = req.getLimit()    != null
                ? req.getLimit()    : DEFAULT_LIMIT;

        // A type filter must be one of the known types; anything else used to
        // return a silent empty list.
        String type = null;
        if (req.getType() != null && !req.getType().isBlank()) {
            type = EstablishmentTypes.normalize(req.getType());
            if (type == null) {
                throw new InvalidRequestException(
                        "Unknown establishment type '" + req.getType()
                        + "'. Expected one of: cafe, restaurant, bar.");
            }
        }

        List<Establishment> results = (type != null)
                ? repo.findNearbyByType(lat, lng, radius, type, limit)
                : repo.findNearby(lat, lng, radius, limit);

        return results.stream()
                // Defensive: the nearby queries JOIN location, but a row can
                // still be missing coordinates. Skipping it here avoids
                // placing a pin at (0, 0) in the Gulf of Guinea.
                .filter(e -> e.getLocation() != null
                        && e.getLocation().getLatitude()  != null
                        && e.getLocation().getLongitude() != null)
                .map(e -> toResponse(e, calcDistance(
                        lat, lng,
                        e.getLocation().getLatitude(),
                        e.getLocation().getLongitude()
                )))
                .collect(Collectors.toList());
    }

    // ── Search ────────────────────────────────────────────────
    public List<EstablishmentResponse> search(String query) {
        return search(query, null, null);
    }

    /**
     * With Overpass enabled, search real OpenStreetMap places, save any new
     * ones, and return those rows - so clients get ordinary establishment ids
     * that favorites can reference. A failed provider call falls back to the
     * local catalogue so search still works when Overpass is down.
     */
    public List<EstablishmentResponse> search(String query, Double lat, Double lng) {
        validateCoordinates(lat, lng);
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) return List.of();

        if (overpassProps.isEnabled()) {
            try {
                List<Place> places = overpassClient.search(
                        q, lat, lng, overpassProps.getRadiusKm(),
                        overpassProps.getMaxResults(), overpassProps.getTimeoutSeconds());

                return places.stream()
                        .map(this::importPlace)
                        .map(e -> toResponse(e, distanceFrom(lat, lng, e)))
                        .sorted(responseOrder(lat, lng))
                        .collect(Collectors.toList());
            } catch (Exception e) {
                log.warn("OpenStreetMap search failed ({}); using the local catalogue",
                        e.getMessage());
            }
        }

        return sortForDisplay(repo.findByNameContainingIgnoreCase(q))
                .stream()
                .map(e -> toResponse(e, distanceFrom(lat, lng, e)))
                .collect(Collectors.toList());
    }

    /** Reuse the row for a known OSM place, otherwise create it once. */
    private Establishment importPlace(Place place) {
        return repo.findByOsmId(place.osmId()).orElseGet(() -> {
            Establishment e = Establishment.builder()
                    .name(limit(place.name(), 150))
                    .description(place.description())
                    .estabType(limit(place.type(), 50))
                    .phone(limit(place.phone(), 20))
                    .address(place.address())
                    .city(limit(place.city(), 100))
                    .osmId(limit(place.osmId(), 100))
                    .build();
            Location location = Location.builder()
                    .establishment(e)
                    .latitude(place.latitude())
                    .longitude(place.longitude())
                    .build();
            e.setLocation(location);
            return repo.save(e);
        });
    }

    /** Keep OSM tags inside the DB column widths so an insert cannot fail. */
    private static String limit(String value, int max) {
        return value == null ? null : value.substring(0, Math.min(value.length(), max));
    }

    private static Comparator<EstablishmentResponse> responseOrder(Double lat, Double lng) {
        if (lat != null && lng != null) {
            return Comparator.comparing(EstablishmentResponse::getDistanceKm,
                    Comparator.nullsLast(Double::compareTo));
        }
        return Comparator.comparing(EstablishmentResponse::getName,
                String.CASE_INSENSITIVE_ORDER);
    }

    private Double distanceFrom(Double lat, Double lng, Establishment e) {
        if (lat == null || lng == null || e.getLocation() == null
                || e.getLocation().getLatitude() == null
                || e.getLocation().getLongitude() == null) return null;
        return calcDistance(lat, lng,
                e.getLocation().getLatitude(), e.getLocation().getLongitude());
    }

    private static void validateCoordinates(Double lat, Double lng) {
        if ((lat == null) != (lng == null)) {
            throw new InvalidRequestException("Latitude and longitude must be supplied together");
        }
        if (lat != null && (lat < -90 || lat > 90 || lng < -180 || lng > 180)) {
            throw new InvalidRequestException("Invalid latitude or longitude");
        }
    }

    // ── Filter by type ────────────────────────────────────────
    public List<EstablishmentResponse> filterByType(String type) {
        String normalized = EstablishmentTypes.normalize(type);
        if (normalized == null) {
            throw new InvalidRequestException(
                    "Unknown establishment type '" + type
                    + "'. Expected one of: cafe, restaurant, bar.");
        }
        return sortForDisplay(repo.findByEstabTypeIgnoreCase(normalized))
                .stream()
                .map(e -> toResponse(e, null))
                .collect(Collectors.toList());
    }

    // ── Get by ID ─────────────────────────────────────────────
    public EstablishmentResponse getById(Long id) {
        Establishment e = repo.findById(id)
                .orElseThrow(() -> new EstablishmentNotFoundException(
                        "Establishment " + id + " was not found"));
        return toResponse(e, null);
    }

    // ── Helpers ───────────────────────────────────────────────
    private EstablishmentResponse toResponse(Establishment e, Double distanceKm) {
        Double lat = e.getLocation() != null ? e.getLocation().getLatitude()  : null;
        Double lng = e.getLocation() != null ? e.getLocation().getLongitude() : null;

        return EstablishmentResponse.builder()
                .establishmentId(e.getEstablishmentId())
                .name(e.getName())
                .description(e.getDescription())
                .estabType(e.getEstabType())
                .phone(e.getPhone())
                .address(e.getAddress())
                .city(e.getCity())
                .latitude(lat)
                .longitude(lng)
                .averageRating(e.getAverageRating())
                .reviewCount(e.getReviewCount())
                .isOpen(e.getIsOpen())
                .distanceKm(distanceKm != null ?
                        Math.round(distanceKm * 100.0) / 100.0 : null)
                .photoUrl(e.getPhotoUrl())
                .build();
    }

    /**
     * The single ordering used by every list endpoint.
     *
     * Postgres sorts NULLs FIRST for {@code ORDER BY x DESC}, so unrated
     * venues used to appear above the best rated ones. The tiebreak on name
     * makes the order deterministic instead of depending on the scan order.
     */
    private static List<Establishment> sortForDisplay(List<Establishment> list) {
        List<Establishment> sorted = new ArrayList<>(list);
        sorted.sort((a, b) -> {
            int byRating = compareRating(a.getAverageRating(), b.getAverageRating());
            if (byRating != 0) return byRating;
            String na = a.getName() == null ? "" : a.getName();
            String nb = b.getName() == null ? "" : b.getName();
            return na.compareToIgnoreCase(nb);
        });
        return sorted;
    }

    /** Descending by rating, with unrated venues last. */
    private static int compareRating(Double a, Double b) {
        if (a == null && b == null) return 0;
        if (a == null) return 1;
        if (b == null) return -1;
        return Double.compare(b, a);
    }

    private double calcDistance(double lat1, double lng1,
                                double lat2, double lng2) {
        final double R    = 6371;
        double       dLat = Math.toRadians(lat2 - lat1);
        double       dLng = Math.toRadians(lng2 - lng1);
        double       a    = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

}
