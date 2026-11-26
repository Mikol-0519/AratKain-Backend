package com.aratkain.repository;

import com.aratkain.entity.Establishment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EstablishmentRepository extends JpaRepository<Establishment, Long> {

    /**
     * Find all nearby using the Haversine formula.
     *
     * The cosine is clamped to [-1, 1] before {@code acos}. Floating point
     * error can push the value a hair outside that range for points almost
     * exactly opposite each other on the globe, and {@code acos} of that
     * returns NaN — which made the {@code <= :radiusKm} comparison false and
     * silently dropped those rows from the result.
     */
    @Query(value = """
        SELECT e.*,
               (6371 * acos(LEAST(1.0, GREATEST(-1.0,
                   cos(radians(:lat)) * cos(radians(l.latitude)) *
                   cos(radians(l.longitude) - radians(:lng)) +
                   sin(radians(:lat)) * sin(radians(l.latitude))
               )))) AS distance_km
        FROM establishments e
        JOIN location l ON e.establishment_id = l.establishment_id
        WHERE (6371 * acos(LEAST(1.0, GREATEST(-1.0,
                   cos(radians(:lat)) * cos(radians(l.latitude)) *
                   cos(radians(l.longitude) - radians(:lng)) +
                   sin(radians(:lat)) * sin(radians(l.latitude))
               )))) <= :radiusKm
        ORDER BY distance_km ASC
        LIMIT :limitVal
        """, nativeQuery = true)
    List<Establishment> findNearby(
            @Param("lat")      double lat,
            @Param("lng")      double lng,
            @Param("radiusKm") double radiusKm,
            @Param("limitVal") int    limit
    );

    // ── Find nearby filtered by type ──────────────────────────
    @Query(value = """
        SELECT e.*,
               (6371 * acos(LEAST(1.0, GREATEST(-1.0,
                   cos(radians(:lat)) * cos(radians(l.latitude)) *
                   cos(radians(l.longitude) - radians(:lng)) +
                   sin(radians(:lat)) * sin(radians(l.latitude))
               )))) AS distance_km
        FROM establishments e
        JOIN location l ON e.establishment_id = l.establishment_id
        WHERE LOWER(e.estab_type) = LOWER(:type)
          AND (6371 * acos(LEAST(1.0, GREATEST(-1.0,
                   cos(radians(:lat)) * cos(radians(l.latitude)) *
                   cos(radians(l.longitude) - radians(:lng)) +
                   sin(radians(:lat)) * sin(radians(l.latitude))
               )))) <= :radiusKm
        ORDER BY distance_km ASC
        LIMIT :limitVal
        """, nativeQuery = true)
    List<Establishment> findNearbyByType(
            @Param("lat")      double lat,
            @Param("lng")      double lng,
            @Param("radiusKm") double radiusKm,
            @Param("type")     String type,
            @Param("limitVal") int    limit
    );

    // ── Search by name ────────────────────────────────────────
    List<Establishment> findByNameContainingIgnoreCase(String name);

    /** Used to avoid importing the same OpenStreetMap place twice. */
    Optional<Establishment> findByOsmId(String osmId);

    // ── Filter by type ────────────────────────────────────────
    List<Establishment> findByEstabTypeIgnoreCase(String type);
}
