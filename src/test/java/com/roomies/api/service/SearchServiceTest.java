package com.roomies.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.enums.SearchMode;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.request.SearchRequest;
import com.roomies.api.service.location.AddressMappingService;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
                .thenReturn(Roommate.builder().id(REQUESTER_ID).build());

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
}
