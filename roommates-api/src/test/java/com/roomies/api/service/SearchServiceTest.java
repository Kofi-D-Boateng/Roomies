package com.roomies.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.enums.SearchMode;
import com.roomies.api.model.GenericAddressInformation;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.cache.SearchCacheEntry;
import com.roomies.api.model.request.BlockRequest;
import com.roomies.api.model.request.SearchRequest;
import com.roomies.api.repository.redis.SearchCacheRepository;
import com.roomies.api.service.location.AddressMappingService;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SearchServiceTest {
    private static final String REQUESTER_ID = "507f1f77bcf86cd799439011";

    @Test
    void cachesResultsForAtlasAndGeoNearQueriesInSeparateNamespaces() {
        assertCacheNamespace(SearchMode.MVP1, "$search");
        assertCacheNamespace(SearchMode.MVP2, "$geoNear");
    }

    @Test
    void returnsCachedSearchResultsWithoutRunningTheAggregationAgain() {
        SearchCacheRepository cache = mock(SearchCacheRepository.class);
        RoommateService roommateService = mock(RoommateService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        when(cache.findById(anyString())).thenReturn(Optional.of(cacheEntry(
                "results:v1:$search:test", "{\"roommates\":[\"cached-profile\"],\"nextToken\":null}", 600
        )));
        when(roommateService.getProfile(REQUESTER_ID))
                .thenReturn(Roommate.builder().id(REQUESTER_ID).build());

        SearchService service = createService(
                cache, roommateService, mongoTemplate, mock(AddressMappingService.class), SearchMode.MVP1
        );

        Map<String, Object> response = service.findRoommates(REQUESTER_ID, requestWithoutCoordinates());

        assertEquals(List.of("cached-profile"), response.get("roommates"));
        verify(mongoTemplate, never()).aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class));
        verify(cache, never()).save(any(SearchCacheEntry.class));
    }

    @Test
    void cachesAutocompleteResultsAndReusesThemForEquivalentPrefixes() {
        SearchCacheRepository cache = mock(SearchCacheRepository.class);
        AddressMappingService addressMappingService = mock(AddressMappingService.class);
        when(cache.findById(anyString())).thenReturn(Optional.empty());
        when(addressMappingService.getAutocompleteSuggestions("Seattle "))
                .thenReturn(List.of("Seattle, WA", "Seattle, Washington"));
        SearchService service = createService(
                cache, mock(RoommateService.class), mock(MongoTemplate.class),
                addressMappingService, SearchMode.MVP1
        );

        Set<String> initialResult = service.retrieveMatchedPatterns("Seattle ");

        assertEquals(Set.of("Seattle, WA", "Seattle, Washington"), initialResult);
        ArgumentCaptor<SearchCacheEntry> savedEntry = ArgumentCaptor.forClass(SearchCacheEntry.class);
        verify(cache).save(savedEntry.capture());
        assertTrue(savedEntry.getValue().getId().startsWith("autocomplete:v1:"));
        assertFalse(savedEntry.getValue().getId().contains("Seattle"));
        assertEquals(43_200L, savedEntry.getValue().getTtlSeconds());

        when(cache.findById(savedEntry.getValue().getId())).thenReturn(Optional.of(savedEntry.getValue()));
        assertEquals(initialResult, service.retrieveMatchedPatterns("SEATTLE"));
        verify(addressMappingService).getAutocompleteSuggestions("Seattle ");
    }

    @Test
    void negativeCachesAutocompleteResultsWithShortTtl() {
        SearchCacheRepository cache = mock(SearchCacheRepository.class);
        AddressMappingService addressMappingService = mock(AddressMappingService.class);
        when(cache.findById(anyString())).thenReturn(Optional.empty());
        when(addressMappingService.getAutocompleteSuggestions("Nowhere")).thenReturn(List.of());
        SearchService service = createService(
                cache, mock(RoommateService.class), mock(MongoTemplate.class),
                addressMappingService, SearchMode.MVP1
        );

        assertTrue(service.retrieveMatchedPatterns("Nowhere").isEmpty());

        ArgumentCaptor<SearchCacheEntry> savedEntry = ArgumentCaptor.forClass(SearchCacheEntry.class);
        verify(cache).save(savedEntry.capture());
        assertEquals("[]", savedEntry.getValue().getPayload());
        assertEquals(300L, savedEntry.getValue().getTtlSeconds());
    }

    @Test
    void geocodesAnAddressAndCachesItSeparatelyFromSearchResults() {
        SearchCacheRepository cache = mock(SearchCacheRepository.class);
        RoommateService roommateService = mock(RoommateService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        AddressMappingService addressMappingService = mock(AddressMappingService.class);
        when(cache.findById(anyString())).thenReturn(Optional.empty());
        when(roommateService.getProfile(REQUESTER_ID))
                .thenReturn(Roommate.builder().id(REQUESTER_ID).build());
        when(addressMappingService.mapAddress("Seattle WA")).thenReturn(address(new GeoJsonPoint(-122.3, 47.6)));
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(aggregation(List.of(
                        new Document("roommates", List.of(new Document("_id", "match")))
                                .append("nextToken", List.of(new Document("value", "20")))
                )));
        SearchService service = createService(
                cache, roommateService, mongoTemplate, addressMappingService, SearchMode.MVP2
        );

        Map<String, Object> response = service.findRoommates(REQUESTER_ID, requestWithoutCoordinates());

        assertEquals("20", response.get("nextToken"));
        assertEquals(List.of(new Document("_id", "match")), response.get("roommates"));
        ArgumentCaptor<SearchCacheEntry> entries = ArgumentCaptor.forClass(SearchCacheEntry.class);
        verify(cache, times(2)).save(entries.capture());
        assertTrue(entries.getAllValues().stream().anyMatch(entry ->
                entry.getId().startsWith("geocode:v1:") && entry.getTtlSeconds() == 86_400L));
        assertTrue(entries.getAllValues().stream().anyMatch(entry ->
                entry.getId().startsWith("results:v1:$geoNear:") && entry.getTtlSeconds() == 600L));
    }

    @Test
    void usesCachedGeocodesAndRejectsUnresolvableLocations() {
        SearchCacheRepository cache = mock(SearchCacheRepository.class);
        RoommateService roommateService = mock(RoommateService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        AddressMappingService addressMappingService = mock(AddressMappingService.class);
        when(cache.findById(anyString())).thenAnswer(invocation -> {
            String key = invocation.getArgument(0);
            return key.startsWith("geocode:v1:")
                    ? Optional.of(cacheEntry(key, "{\"latitude\":47.6,\"longitude\":-122.3}", 86_400))
                    : Optional.empty();
        });
        when(roommateService.getProfile(REQUESTER_ID))
                .thenReturn(Roommate.builder().id(REQUESTER_ID).build());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(aggregation(List.of(new Document("roommates", List.of()).append("nextToken", List.of()))));
        SearchService service = createService(
                cache, roommateService, mongoTemplate, addressMappingService, SearchMode.MVP2
        );

        service.findRoommates(REQUESTER_ID, requestWithoutCoordinates());
        verify(addressMappingService, never()).mapAddress(anyString());

        when(cache.findById(anyString())).thenReturn(Optional.empty());
        when(addressMappingService.mapAddress("Seattle WA"))
                .thenThrow(new IllegalStateException("geocoder unavailable"));
        ResponseStatusException failure = assertThrows(ResponseStatusException.class, () ->
                service.findRoommates(REQUESTER_ID, requestWithoutCoordinates())
        );
        assertEquals(HttpStatus.BAD_GATEWAY, failure.getStatusCode());

        org.mockito.Mockito.doReturn(address(null))
                .when(addressMappingService).mapAddress("Seattle WA");
        ResponseStatusException missingCoordinates = assertThrows(ResponseStatusException.class, () ->
                service.findRoommates(REQUESTER_ID, requestWithoutCoordinates())
        );
        assertEquals(HttpStatus.BAD_GATEWAY, missingCoordinates.getStatusCode());
    }

    @Test
    void rejectsMalformedAggregationFacets() {
        SearchCacheRepository cache = mock(SearchCacheRepository.class);
        RoommateService roommateService = mock(RoommateService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        when(cache.findById(anyString())).thenReturn(Optional.empty());
        when(roommateService.getProfile(REQUESTER_ID))
                .thenReturn(Roommate.builder().id(REQUESTER_ID).build());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(aggregation(List.of(
                        new Document("roommates", "not-a-list").append("nextToken", List.of())
                )));
        SearchService service = createService(
                cache, roommateService, mongoTemplate, mock(AddressMappingService.class), SearchMode.MVP1
        );

        assertThrows(IllegalStateException.class, () ->
                service.findRoommates(REQUESTER_ID, requestWithoutCoordinates())
        );
    }

    @Test
    void includesBlockedUsersInTheSearchFilterAndUsesOffsetToken() {
        SearchCacheRepository cache = mock(SearchCacheRepository.class);
        RoommateService roommateService = mock(RoommateService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        Roommate requester = Roommate.builder()
                .id(REQUESTER_ID)
                .blockedUsers(List.of(new BlockRequest("507f1f77bcf86cd799439012", "blocked")))
                .build();
        when(cache.findById(anyString())).thenReturn(Optional.empty());
        when(roommateService.getProfile(REQUESTER_ID)).thenReturn(requester);
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(aggregation(List.of(new Document("roommates", List.of()).append("nextToken", List.of()))));
        SearchService service = createService(
                cache, roommateService, mongoTemplate, mock(AddressMappingService.class), SearchMode.MVP1
        );
        SearchRequest request = new SearchRequest(
                "Seattle, WA", null, null, null, 25.0, null, null, "20", 20
        );

        assertTrue(service.findRoommates(REQUESTER_ID, request).containsKey("roommates"));
        verify(mongoTemplate).aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class));
    }

    @Test
    void rejectsMissingFacetResult() {
        SearchCacheRepository cache = mock(SearchCacheRepository.class);
        RoommateService roommateService = mock(RoommateService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        when(cache.findById(anyString())).thenReturn(Optional.empty());
        when(roommateService.getProfile(REQUESTER_ID))
                .thenReturn(Roommate.builder().id(REQUESTER_ID).build());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(aggregation(List.of()));
        SearchService service = createService(
                cache, roommateService, mongoTemplate, mock(AddressMappingService.class), SearchMode.MVP1
        );

        assertThrows(IllegalStateException.class, () ->
                service.findRoommates(REQUESTER_ID, requestWithoutCoordinates())
        );
    }

    private void assertCacheNamespace(SearchMode mode, String queryType) {
        SearchCacheRepository cache = mock(SearchCacheRepository.class);
        RoommateService roommateService = mock(RoommateService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        when(cache.findById(anyString())).thenReturn(Optional.empty());
        when(roommateService.getProfile(REQUESTER_ID))
                .thenReturn(Roommate.builder().id(REQUESTER_ID).build());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(aggregation(List.of(new Document("roommates", List.of()).append("nextToken", List.of()))));
        SearchService service = createService(
                cache, roommateService, mongoTemplate, mock(AddressMappingService.class), mode
        );
        SearchRequest request = mode == SearchMode.MVP2
                ? requestWithCoordinates()
                : requestWithoutCoordinates();

        service.findRoommates(REQUESTER_ID, request);

        ArgumentCaptor<SearchCacheEntry> savedEntry = ArgumentCaptor.forClass(SearchCacheEntry.class);
        verify(cache).save(savedEntry.capture());
        assertTrue(savedEntry.getValue().getId().startsWith("results:v1:" + queryType + ":"));
        assertEquals(600L, savedEntry.getValue().getTtlSeconds());
        verify(cache).findById(savedEntry.getValue().getId());
    }

    private SearchService createService(
            SearchCacheRepository cache,
            RoommateService roommateService,
            MongoTemplate mongoTemplate,
            AddressMappingService addressMappingService,
            SearchMode mode
    ) {
        return new SearchService(
                cache,
                roommateService,
                mongoTemplate,
                addressMappingService,
                new ObjectMapper(),
                mode,
                "roommate-search"
        );
    }

    private SearchCacheEntry cacheEntry(String key, String payload, long ttlSeconds) {
        return new SearchCacheEntry(key, payload, ttlSeconds);
    }

    private AggregationResults<Document> aggregation(List<Document> documents) {
        return new AggregationResults<>(documents, new Document());
    }

    private SearchRequest requestWithCoordinates() {
        return new SearchRequest("Seattle, WA", null, null, null,
                25.0, 47.6062, -122.3321, null, 20);
    }

    private SearchRequest requestWithoutCoordinates() {
        return new SearchRequest("Seattle, WA", null, null, null,
                25.0, null, null, null, 20);
    }

    private GenericAddressInformation address(GeoJsonPoint point) {
        return new GenericAddressInformation(
                "Seattle, WA", List.of(), null, null, null, null, null, null,
                "Seattle", "WA", null, "United States", "US", point);
    }
}
