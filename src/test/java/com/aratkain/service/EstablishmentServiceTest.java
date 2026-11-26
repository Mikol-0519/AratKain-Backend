package com.aratkain.service;

import com.aratkain.dto.EstablishmentDtos.EstablishmentResponse;
import com.aratkain.entity.Establishment;
import com.aratkain.exception.ApiException.InvalidRequestException;
import com.aratkain.places.OverpassClient;
import com.aratkain.places.OverpassClient.Place;
import com.aratkain.places.OverpassProperties;
import com.aratkain.repository.EstablishmentRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Listing order, type filtering, and the OpenStreetMap search path.
 */
class EstablishmentServiceTest {

    private final EstablishmentRepository repo     = mock(EstablishmentRepository.class);
    private final OverpassClient         client    = mock(OverpassClient.class);
    private final OverpassProperties     props     = mock(OverpassProperties.class);
    private final EstablishmentService   service   = new EstablishmentService(repo, client, props);

    @Test
    void unratedVenuesSortLastAndTiesBreakOnName() {
        when(repo.findAll()).thenReturn(List.of(
                place(1L, "Zulu",  4.0),
                place(2L, "Alpha", null),   // unrated - must not come first
                place(3L, "Beta",  4.0)));  // tie on rating - broken by name

        var names = service.getAll().stream()
                .map(EstablishmentResponse::getName)
                .toList();

        assertEquals(List.of("Beta", "Zulu", "Alpha"), names);
    }

    @Test
    void typeFilterIsCaseAndWhitespaceInsensitive() {
        when(repo.findByEstabTypeIgnoreCase("cafe")).thenReturn(List.of(place(1L, "Kopi", 4.0)));

        var out = service.filterByType(" Cafe ");

        assertEquals(1, out.size());
        assertEquals("Kopi", out.get(0).getName());
    }

    @Test
    void unknownTypeIsRejectedInsteadOfReturningAnEmptyList() {
        assertThrows(InvalidRequestException.class, () -> service.filterByType("Café"));
    }

    @Test
    void searchUsesLocalCatalogueWhenOverpassIsDisabled() {
        when(props.isEnabled()).thenReturn(false);
        when(repo.findByNameContainingIgnoreCase("Kopi")).thenReturn(List.of(place(1L, "Kopi", 4.0)));

        assertEquals("Kopi", service.search("Kopi").get(0).getName());
    }

    @Test
    void searchPersistsNewPlacesAndReusesOnesAlreadyImported() {
        enableProvider();
        Place fresh = new Place("node/1", "New Cafe", "cafe", 10.0, 123.0,
                "Main St 1", "Cebu", "123", "coffee");
        Place known = new Place("way/2", "Known Bar", "bar", 10.1, 123.1,
                null, null, null, null);
        when(client.search(anyString(), isNull(), isNull(), anyDouble(), anyInt(), anyInt()))
                .thenReturn(List.of(fresh, known));

        when(repo.findByOsmId("node/1")).thenReturn(Optional.empty());
        when(repo.findByOsmId("way/2"))
                .thenReturn(Optional.of(place(9L, "Known Bar", null)));
        when(repo.save(any(Establishment.class))).thenAnswer(invocation -> {
            Establishment saved = invocation.getArgument(0);
            saved.setEstablishmentId(42L);
            return saved;
        });

        var out = service.search("coffee");

        // Sorted by name: both are unrated, so no distance to order them by.
        assertEquals(List.of("Known Bar", "New Cafe"),
                out.stream().map(EstablishmentResponse::getName).toList());
        assertEquals(9L, out.get(0).getEstablishmentId());
        assertEquals(42L, out.get(1).getEstablishmentId());
        assertEquals("cafe", out.get(1).getEstabType());
        assertEquals("Main St 1", out.get(1).getAddress());
        verify(repo).save(any(Establishment.class));   // only the new place is inserted
    }

    @Test
    void searchFallsBackToLocalCatalogueWhenOverpassFails() {
        enableProvider();
        when(client.search(anyString(), nullable(Double.class), nullable(Double.class),
                anyDouble(), anyInt(), anyInt()))
                .thenThrow(new IllegalStateException("Overpass unavailable"));
        when(repo.findByNameContainingIgnoreCase("Kopi")).thenReturn(List.of(place(1L, "Kopi", 4.0)));

        assertEquals("Kopi", service.search("Kopi").get(0).getName());
    }

    @Test
    void searchRejectsHalfACoordinatePair() {
        assertThrows(InvalidRequestException.class, () -> service.search("coffee", 10.0, null));
    }

    private void enableProvider() {
        when(props.isEnabled()).thenReturn(true);
        when(props.getRadiusKm()).thenReturn(10.0);
        when(props.getMaxResults()).thenReturn(25);
        when(props.getTimeoutSeconds()).thenReturn(20);
    }

    private static Establishment place(long id, String name, Double rating) {
        return Establishment.builder()
                .establishmentId(id)
                .name(name)
                .averageRating(rating)
                .build();
    }
}
