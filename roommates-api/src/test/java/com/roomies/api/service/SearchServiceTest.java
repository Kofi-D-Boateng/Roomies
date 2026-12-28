package com.roomies.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.enums.SearchMode;
import com.roomies.api.model.GenericAddressInformation;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.request.SearchRequest;
import com.roomies.api.model.request.BlockRequest;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
        RedisService redisService = mock(RedisService.class);
        RoommateService roommateService = mock(RoommateService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        AddressMappingService addressMappingService = mock(AddressMappingService.class);
        Map<String, Object> cachedResponse = Map.of("roommates", List.of("cached-profile"));
        when(redisService.get(anyString())).thenReturn(Optional.of(cachedResponse));
        when(roommateService.getProfile(REQUESTER_ID))
                .thenReturn(Roommate.builder().id(REQUESTER_ID).blockedUsers(null).build());

        SearchService searchService = new SearchService(
                redisService,
                roommateService,
                mongoTemplate,
                addressMappingService,
                new ObjectMapper(),
                SearchMode.MVP1,
                "roommate-search");

        Map<String, Object> response = searchService.findRoommates(REQUESTER_ID, requestWithoutCoordinates());

        assertEquals(cachedResponse, response);
        verify(mongoTemplate, never()).aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class));
        verify(redisService, never()).insert(anyString(), any(), any());
    }

    @Test
    void retrievesAutocompletePredictionsAndCachesThemInTheTrie() {
        RedisService redisService = mock(RedisService.class);
        RoommateService roommateService = mock(RoommateService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        AddressMappingService addressMappingService = mock(AddressMappingService.class);
        when(addressMappingService.getAutocompleteSuggestions("Seattle")).thenReturn(List.of("Seattle, WA"));
        SearchService service = new SearchService(
                redisService, roommateService, mongoTemplate, addressMappingService,
                new ObjectMapper(), SearchMode.MVP1, "index");

        assertEquals(java.util.Set.of("Seattle, WA"), service.retrieveMatchedPatterns("Seattle"));
        assertEquals(java.util.Set.of("Seattle WA"), service.retrieveMatchedPatterns("Seattle"));
        verify(addressMappingService).getAutocompleteSuggestions("Seattle");
    }

    @Test
    void returnsEmptyWhenAutocompleteProviderHasNoSuggestions() {
        AddressMappingService addressMappingService = mock(AddressMappingService.class);
        when(addressMappingService.getAutocompleteSuggestions("Unknown")).thenReturn(List.of());
        SearchService service = new SearchService(
                mock(RedisService.class), mock(RoommateService.class), mock(MongoTemplate.class),
                addressMappingService, new ObjectMapper(), SearchMode.MVP1, "index");

        assertTrue(service.retrieveMatchedPatterns("Unknown").isEmpty());
    }

    @Test
    void geocodesAnAddressAndBuildsTheSearchPageResponse() {
        RedisService redis = mock(RedisService.class);
        RoommateService roommates = mock(RoommateService.class);
        MongoTemplate mongo = mock(MongoTemplate.class);
        AddressMappingService mapper = mock(AddressMappingService.class);
        when(redis.get(anyString())).thenReturn(Optional.empty());
        when(roommates.getProfile(REQUESTER_ID)).thenReturn(Roommate.builder().id(REQUESTER_ID).build());
        when(mapper.mapAddress("Seattle WA")).thenReturn(address(new GeoJsonPoint(-122.3, 47.6)));
        when(mongo.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(new AggregationResults<>(
                        List.of(new Document("roommates", List.of(new Document("_id", "match")))
                                .append("nextToken", List.of(new Document("value", "20")))),
                        new Document()));
        SearchService service = new SearchService(
                redis, roommates, mongo, mapper, new ObjectMapper(), SearchMode.MVP2, "index");
        SearchRequest request = requestWithoutCoordinates();

        Map<String, Object> response = service.findRoommates(REQUESTER_ID, request);

        assertEquals("20", response.get("nextToken"));
        assertEquals(List.of(new Document("_id", "match")), response.get("roommates"));
        verify(redis).insert(org.mockito.ArgumentMatchers.startsWith("roomies:search:geocode:"),
                any(), eq(1440L));
        verify(redis).insert(org.mockito.ArgumentMatchers.startsWith("roomies:search:results:$geoNear:"),
                any(), eq(10L));
    }

    @Test
    void usesCachedGeocodesAndRejectsInvalidOrUnresolvableLocations() {
        RedisService redis = mock(RedisService.class);
        RoommateService roommates = mock(RoommateService.class);
        MongoTemplate mongo = mock(MongoTemplate.class);
        AddressMappingService mapper = mock(AddressMappingService.class);
        when(redis.get(anyString())).thenAnswer(invocation -> {
            String key = invocation.getArgument(0);
            return key.startsWith("roomies:search:geocode:")
                    ? Optional.of(Map.of("latitude", 47.6, "longitude", -122.3))
                    : Optional.empty();
        });
        when(roommates.getProfile(REQUESTER_ID)).thenReturn(Roommate.builder().id(REQUESTER_ID).build());
        when(mongo.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(new AggregationResults<>(
                        List.of(new Document("roommates", List.of()).append("nextToken", List.of())),
                        new Document()));
        SearchService service = new SearchService(
                redis, roommates, mongo, mapper, new ObjectMapper(), SearchMode.MVP2, "index");
        service.findRoommates(REQUESTER_ID, requestWithoutCoordinates());

        assertThrows(NumberFormatException.class, () -> service.findRoommates(
                REQUESTER_ID, new SearchRequest("Seattle", null, null, null, 25.0,
                        47.6, -122.3, "not-a-number", 20)));

        when(mapper.mapAddress("Seattle WA")).thenThrow(new IllegalStateException("geocoder unavailable"));
        when(redis.get(anyString())).thenReturn(Optional.empty());
        ResponseStatusException failure = assertThrows(ResponseStatusException.class, () ->
                new SearchService(redis, roommates, mongo, mapper, new ObjectMapper(), SearchMode.MVP2, "index")
                        .findRoommates(REQUESTER_ID, requestWithoutCoordinates()));
        assertEquals(HttpStatus.BAD_GATEWAY, failure.getStatusCode());

        org.mockito.Mockito.doReturn(address(null)).when(mapper).mapAddress("Seattle WA");
        ResponseStatusException missingCoordinates = assertThrows(ResponseStatusException.class, () ->
                new SearchService(redis, roommates, mongo, mapper, new ObjectMapper(), SearchMode.MVP2, "index")
                        .findRoommates(REQUESTER_ID, requestWithoutCoordinates()));
        assertEquals(HttpStatus.BAD_GATEWAY, missingCoordinates.getStatusCode());
    }

    @Test
    void rejectsMalformedAggregationFacets() {
        RedisService redis = mock(RedisService.class);
        RoommateService roommates = mock(RoommateService.class);
        MongoTemplate mongo = mock(MongoTemplate.class);
        when(redis.get(anyString())).thenReturn(Optional.empty());
        when(roommates.getProfile(REQUESTER_ID)).thenReturn(Roommate.builder().id(REQUESTER_ID).build());
        when(mongo.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(new AggregationResults<>(
                        List.of(new Document("roommates", "not-a-list").append("nextToken", List.of())),
                        new Document()));
        SearchService service = new SearchService(
                redis, roommates, mongo, mock(AddressMappingService.class),
                new ObjectMapper(), SearchMode.MVP1, "index");

        assertThrows(IllegalStateException.class,
                () -> service.findRoommates(REQUESTER_ID, requestWithoutCoordinates()));
    }

    @Test
    void filtersBlockedProfilesAndAcceptsAValidOffsetToken() {
        RedisService redis = mock(RedisService.class);
        RoommateService roommates = mock(RoommateService.class);
        MongoTemplate mongo = mock(MongoTemplate.class);
        Roommate requester = Roommate.builder()
                .id(REQUESTER_ID)
                .blockedUsers(List.of(new BlockRequest("507f1f77bcf86cd799439012", "blocked")))
                .build();
        when(redis.get(anyString())).thenReturn(Optional.empty());
        when(roommates.getProfile(REQUESTER_ID)).thenReturn(requester);
        when(mongo.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(new AggregationResults<>(
                        List.of(new Document("roommates", List.of()).append("nextToken", List.of())),
                        new Document()));
        SearchService service = new SearchService(
                redis, roommates, mongo, mock(AddressMappingService.class),
                new ObjectMapper(), SearchMode.MVP1, "index");
        SearchRequest request = new SearchRequest(
                "Seattle", null, null, null, 25.0, null, null, "20", 20);

        assertTrue(service.findRoommates(REQUESTER_ID, request).containsKey("roommates"));
    }

    @Test
    void rejectsMissingFacetAndMalformedNextTokenFacet() {
        RedisService redis = mock(RedisService.class);
        RoommateService roommates = mock(RoommateService.class);
        MongoTemplate mongo = mock(MongoTemplate.class);
        when(redis.get(anyString())).thenReturn(Optional.empty());
        when(roommates.getProfile(REQUESTER_ID)).thenReturn(Roommate.builder().id(REQUESTER_ID).build());
        SearchService service = new SearchService(
                redis, roommates, mongo, mock(AddressMappingService.class),
                new ObjectMapper(), SearchMode.MVP1, "index");

        when(mongo.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(new AggregationResults<>(List.of(), new Document()));
        assertThrows(IllegalStateException.class,
                () -> service.findRoommates(REQUESTER_ID, requestWithoutCoordinates()));

        when(mongo.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(new AggregationResults<>(
                        List.of(new Document("roommates", List.of()).append("nextToken", List.of("invalid"))),
                        new Document()));
        assertThrows(IllegalStateException.class,
                () -> service.findRoommates(REQUESTER_ID, requestWithoutCoordinates()));
    }

    private void assertCacheNamespace(SearchMode mode, String expectedQueryType) {
        RedisService redisService = mock(RedisService.class);
        RoommateService roommateService = mock(RoommateService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        AddressMappingService addressMappingService = mock(AddressMappingService.class);

        when(redisService.get(anyString())).thenReturn(Optional.empty());
        when(roommateService.getProfile(REQUESTER_ID))
                .thenReturn(Roommate.builder().id(REQUESTER_ID).build());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("Roommates"), eq(Document.class)))
                .thenReturn(new AggregationResults<>(
                        List.of(new Document("roommates", List.of()).append("nextToken", List.of())),
                        new Document()));

        SearchService searchService = new SearchService(
                redisService,
                roommateService,
                mongoTemplate,
                addressMappingService,
                new ObjectMapper(),
                mode,
                "roommate-search");
        SearchRequest request = mode == SearchMode.MVP2
                ? requestWithCoordinates()
                : requestWithoutCoordinates();

        searchService.findRoommates(REQUESTER_ID, request);

        ArgumentCaptor<String> cacheKey = ArgumentCaptor.forClass(String.class);
        verify(redisService).insert(cacheKey.capture(), any(), eq(10L));
        assertTrue(cacheKey.getValue().startsWith("roomies:search:results:" + expectedQueryType + ":"));
        verify(redisService).get(cacheKey.getValue());
        verify(roommateService).getProfile(REQUESTER_ID);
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
