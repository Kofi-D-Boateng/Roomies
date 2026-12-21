package com.roomies.api.model.request;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchRequestTest {

    @Test
    void suppliesDefaultPageSizeAndChecksCoordinatePairs() {
        SearchRequest defaultSize = new SearchRequest(
                "Seattle", null, null, null, 25.0, null, null, null, null);
        assertEquals(SearchRequest.DEFAULT_PAGE_SIZE, defaultSize.pageSize());
        assertTrue(defaultSize.isCoordinatePairValid());

        SearchRequest withCoordinates = new SearchRequest(
                "Seattle", null, null, null, 25.0, 47.6, -122.3, null, 20);
        assertTrue(withCoordinates.isCoordinatePairValid());

        SearchRequest withOnlyLatitude = new SearchRequest(
                "Seattle", null, null, null, 25.0, 47.6, null, null, 20);
        assertFalse(withOnlyLatitude.isCoordinatePairValid());
    }
}
