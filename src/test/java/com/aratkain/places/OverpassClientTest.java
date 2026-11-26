package com.aratkain.places;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Query building and response parsing - the two parts that can be checked
 * without making a request to Overpass.
 */
class OverpassClientTest {

    private final OverpassClient client =
            new OverpassClient(new OverpassProperties(), new ObjectMapper());

    @Test
    void queryUsesLocationWhenTheClientHasOne() {
        String ql = OverpassClient.buildQuery("Starbucks (Cebu)!", 10.3157, 123.8854,
                5.0, 12, 20);

        assertTrue(ql.contains("(around:5000,10.315700,123.885400)"));
        assertTrue(ql.contains("[\"name\"~\"Starbucks.*Cebu\",i]"));
        assertTrue(ql.contains("out center 12;"));
        assertFalse(ql.contains("(Cebu)"), "regex metacharacters must not reach Overpass");
    }

    @Test
    void queryWithoutLocationSearchesEverywhere() {
        String ql = OverpassClient.buildQuery("cafe", null, null, 10.0, 25, 20);

        assertFalse(ql.contains("around"));
        assertTrue(ql.contains("[\"amenity\"~\"^(restaurant|cafe|bar|pub|fast_food|ice_cream)$\"]"));
    }

    @Test
    void blankQueriesAreRejected() {
        assertNull(OverpassClient.buildQuery("  !!  ", 10.0, 123.0, 10.0, 25, 20));
    }

    @Test
    void parsesNodesAndWayCentersAndSkipsIncompleteElements() {
        String json = """
                {"elements": [
                  {"type":"node","id":1,"lat":10.1,"lon":123.1,"tags":{
                    "name":"Cafe A","amenity":"cafe","addr:street":"Main St",
                    "addr:housenumber":"1","addr:city":"Cebu","phone":"123","cuisine":"coffee"}},
                  {"type":"way","id":2,"center":{"lat":10.2,"lon":123.2},"tags":{
                    "name":"Bar B","amenity":"bar"}},
                  {"type":"node","id":3,"lat":10.3,"lon":123.3,"tags":{"amenity":"restaurant"}},
                  {"type":"node","id":4,"tags":{"name":"No coordinates","amenity":"cafe"}}
                ]}
                """;

        List<OverpassClient.Place> places = client.parse(json);

        assertEquals(2, places.size());
        assertEquals("node/1", places.get(0).osmId());
        assertEquals("Cafe A", places.get(0).name());
        assertEquals("cafe", places.get(0).type());
        assertEquals(10.1, places.get(0).latitude());
        assertEquals("Main St 1", places.get(0).address());
        assertEquals("Cebu", places.get(0).city());
        assertEquals("123", places.get(0).phone());
        assertEquals("coffee", places.get(0).description());
        assertEquals("way/2", places.get(1).osmId());
        assertEquals("bar", places.get(1).type());
        assertEquals(123.2, places.get(1).longitude());
        assertNull(places.get(1).address());
    }
}
