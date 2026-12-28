package com.roomies.api.controller;

import com.roomies.api.model.request.SearchRequest;
import com.roomies.api.service.SearchService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SearchControllerTest {

    @Test
    void autocompleteRejectsBlankInputAndReturnsSuggestions() {
        SearchService service = mock(SearchService.class);
        SearchController controller = new SearchController(service);

        assertEquals(HttpStatus.BAD_REQUEST, controller.autocompletion("  ").getStatusCode());
        when(service.retrieveMatchedPatterns("Seattle")).thenReturn(Set.of("Seattle, WA"));
        assertEquals(Set.of("Seattle, WA"), controller.autocompletion("Seattle").getBody());
    }

    @Test
    void roommateSearchRejectsInvalidIdsAndDelegatesValidRequests() {
        SearchService service = mock(SearchService.class);
        SearchController controller = new SearchController(service);
        SearchRequest searchRequest = new SearchRequest(
                "Seattle, WA", null, null, null, 25.0, null, null, null, 20);

        assertEquals(HttpStatus.BAD_REQUEST,
                controller.findRoommates("not-an-object-id", searchRequest).getStatusCode());
        Map<String, Object> results = Map.of("roommates", Set.of());
        when(service.findRoommates("507f1f77bcf86cd799439011", searchRequest)).thenReturn(results);
        assertSame(results,
                controller.findRoommates("507f1f77bcf86cd799439011", searchRequest).getBody());
    }
}
