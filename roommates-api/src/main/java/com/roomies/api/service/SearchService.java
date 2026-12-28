package com.roomies.api.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.enums.SearchMode;
import com.roomies.api.enums.StreetAbbreviation;
import com.roomies.api.model.GenericAddressInformation;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.request.BlockRequest;
import com.roomies.api.model.request.SearchRequest;
import com.roomies.api.service.location.AddressMappingService;
import com.roomies.api.util.Utils;
import com.roomies.api.util.custom.AddressTrie;
import lombok.NonNull;

import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SearchService {

    private static final String ROOMMATE_COLLECTION = "Roommates";
    private static final String GEOCODE_CACHE_PREFIX = "roomies:search:geocode:";
    private static final String RESULT_CACHE_PREFIX = "roomies:search:results:";
    private static final long RESULT_CACHE_MINUTES = 10L;
    private static final long GEOCODE_CACHE_MINUTES = 24L * 60L;
    private static final double METERS_PER_MILE = 1609.344;

    private final AddressTrie addressTrie = new AddressTrie();
    private final RedisService redisService;
    private final RoommateService roommateService;
    private final MongoTemplate mongoTemplate;
    private final AddressMappingService addressMappingService;
    private final ObjectMapper objectMapper;
    private final SearchMode searchMode;
    private final String atlasIndexName;

    public SearchService(
            RedisService redisService,
            RoommateService roommateService,
            MongoTemplate mongoTemplate,
            AddressMappingService addressMappingService,
            ObjectMapper objectMapper,
            @Value("${roomies.search.mode:MVP1}") SearchMode searchMode,
            @Value("${roomies.search.atlas-index:roommate-search}") String atlasIndexName) {
        this.redisService = redisService;
        this.roommateService = roommateService;
        this.mongoTemplate = mongoTemplate;
        this.addressMappingService = addressMappingService;
        this.objectMapper = objectMapper;
        this.searchMode = searchMode;
        this.atlasIndexName = atlasIndexName;
    }

    public Set<String> retrieveMatchedPatterns(@NonNull String value) {
        String normalizedAddress = buildSearchableString(value);
        Set<String> addresses = addressTrie.getMatches(normalizedAddress);
        if (!addresses.isEmpty()) {
            return addresses;
        }

        List<String> predictions = addressMappingService.getAutocompleteSuggestions(value);

        if (predictions.isEmpty()) {
            return Set.of();
        }

        addresses = predictions.stream().collect(Collectors.toSet());
        addresses.forEach(address -> addressTrie.insert(
                buildSearchableString(address),
                0.0,
                0.0,
                address.split("[, ]+")[address.split("[, ]+").length - 1]));

        return addresses;
    }

    public Map<String, Object> findRoommates(@NonNull String id, @NonNull SearchRequest request) {
        int offset = resolveOffset(request.nextToken());

        Roommate requester = roommateService.getProfile(id);
        Map<String, Object> requesterFilter = buildRequesterFilter(id, requester);
        List<AggregationOperation> pipeline = new ArrayList<>();
        String mongoQueryType;
        Document queryDefinition;

        if (searchMode == SearchMode.MVP1) {
            Document searchStage = buildAtlasSearch(normalizeAddress(request.address()));
            Document sortStage = new Document("searchScore", -1).append("_id", 1);
            pipeline.add(context -> new Document("$search", searchStage));
            pipeline.add(context -> new Document("$match", requesterFilter));
            pipeline.add(context -> new Document("$addFields",
                    new Document("searchScore", new Document("$meta", "searchScore"))));
            pipeline.add(context -> new Document("$sort", sortStage));
            mongoQueryType = "$search";
            queryDefinition = new Document("$search", searchStage)
                    .append("$match", requesterFilter)
                    .append("$addFields", new Document("searchScore", new Document("$meta", "searchScore")))
                    .append("$sort", sortStage);
        } else {
            GeoJsonPoint searchPoint = resolveSearchPoint(request);
            double maximumDistance = distanceInMeters(request.distance());
            Document geoNearStage = new Document("near", searchPoint)
                    .append("key", "location.geoPoint")
                    .append("distanceField", "distanceMeters")
                    .append("maxDistance", maximumDistance)
                    .append("spherical", true)
                    .append("query", requesterFilter);
            Document sortStage = new Document("distanceMeters", 1).append("_id", 1);
            pipeline.add(context -> new Document("$geoNear", geoNearStage));
            pipeline.add(context -> new Document("$sort", sortStage));
            mongoQueryType = "$geoNear";
            queryDefinition = new Document("$geoNear", new Document("near",
                    new Document("type", "Point")
                            .append("coordinates", List.of(searchPoint.getX(), searchPoint.getY())))
                    .append("key", "location.geoPoint")
                    .append("distanceField", "distanceMeters")
                    .append("maxDistance", maximumDistance)
                    .append("spherical", true)
                    .append("query", requesterFilter))
                    .append("$sort", sortStage);
        }

        Document paginationFacet = buildPaginationFacet(offset, request.pageSize());
        pipeline.add(context -> new Document("$facet", paginationFacet));

        String cacheKey = resultCacheKey(mongoQueryType, queryDefinition, paginationFacet);
        Optional<Map<String, Object>> cachedResponse = getCachedResponse(cacheKey);
        if (cachedResponse.isPresent()) {
            return cachedResponse.get();
        }

        Aggregation aggregation = Aggregation.newAggregation(pipeline);
        AggregationResults<Document> results =
                mongoTemplate.aggregate(aggregation, ROOMMATE_COLLECTION, Document.class);
        Map<String, Object> response = buildResponse(results.getUniqueMappedResult());

        redisService.insert(cacheKey, response, RESULT_CACHE_MINUTES);
        return response;
    }

    private Document buildAtlasSearch(String address) {
        Document textSearch = new Document("text", new Document("query", address)
                .append("path", List.of(
                        "location.formattedAddress",
                        "location.addressLines",
                        "location.buildingName",
                        "location.streetNumber",
                        "location.street",
                        "location.unit",
                        "location.subLocality",
                        "location.subAdministrativeArea",
                        "location.locality",
                        "location.administrativeArea",
                        "location.postalCode",
                        "location.country",
                        "location.countryCode")));
        return new Document("index", atlasIndexName)
                .append("compound", new Document("must", List.of(textSearch)));
    }

    private Map<String, Object> buildRequesterFilter(String id, Roommate requester) {
        List<Object> blockedIds = requester.getBlockedUsers() == null
                ? List.of()
                : requester.getBlockedUsers().stream()
                        .map(BlockRequest::blockedId)
                        .map(Utils::toMongoId)
                        .sorted(Comparator.comparing(Object::toString))
                        .toList();

        Document idFilter = new Document("$ne", Utils.toMongoId(id));
        if (!blockedIds.isEmpty()) {
            idFilter.append("$nin", blockedIds);
        }

        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("authorized", true);
        filter.put("_id", idFilter);
        filter.put("blockedUsers.blockedId", new Document("$ne", id));
        return filter;
    }

    private Document buildPaginationFacet(int offset, int pageSize) {
        List<Document> roommatePipeline = List.of(
                new Document("$skip", offset),
                new Document("$limit", pageSize),
                new Document("$project", Utils.roommateSearchProjection()));
        List<Document> nextTokenPipeline = List.of(
                new Document("$skip", offset + pageSize),
                new Document("$limit", 1),
                new Document("$project", new Document("_id", 0)
                        .append("value", new Document("$literal", Integer.toString(offset + pageSize)))));

        return new Document("roommates", roommatePipeline)
                .append("nextToken", nextTokenPipeline);
    }

    private Map<String, Object> buildResponse(Document facetResult) {
        if (facetResult == null) {
            throw new IllegalStateException("Search aggregation did not return a facet result");
        }
        List<?> roommates = requireList(facetResult, "roommates");
        List<?> nextTokenCandidates = requireList(facetResult, "nextToken");

        Map<String, Object> response = new LinkedHashMap<>();
        String nextToken = null;
        if (!nextTokenCandidates.isEmpty()) {
            if (!(nextTokenCandidates.get(0) instanceof Document nextTokenDocument)) {
                throw new IllegalStateException("Search aggregation returned an invalid nextToken facet");
            }
            nextToken = nextTokenDocument.getString("value");
        }
        response.put("nextToken", nextToken);
        response.put("roommates", roommates);
        return response;
    }

    private List<?> requireList(Document document, String key) {
        Object value = document.get(key);
        if (value instanceof List<?> list) {
            return list;
        }
        throw new IllegalStateException("Search aggregation returned an invalid " + key + " facet");
    }

    private GeoJsonPoint resolveSearchPoint(SearchRequest request) {
        if (request.latitude() != null && request.longitude() != null) {
            return new GeoJsonPoint(request.longitude(), request.latitude());
        }

        String address = normalizeAddress(request.address());
        String cacheKey = GEOCODE_CACHE_PREFIX + Utils.sha256(address);
        return redisService.get(cacheKey)
                .map(value -> objectMapper.convertValue(value, Coordinate.class))
                .map(Coordinate::toPoint)
                .orElseGet(() -> getGeoJsonPoint(address, cacheKey));
    }

    private GeoJsonPoint getGeoJsonPoint(String address, String cacheKey) {
        GenericAddressInformation addressInformation;
        try {
            addressInformation = addressMappingService.mapAddress(address);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Could not resolve the search location",
                    exception);
        }
        GeoJsonPoint point = addressInformation.geoPoint();
        if (point == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Could not resolve coordinates for the search location");
        }
        Coordinate coordinate = new Coordinate(point.getY(), point.getX());
        redisService.insert(cacheKey, coordinate, GEOCODE_CACHE_MINUTES);
        return point;
    }

    private Optional<Map<String, Object>> getCachedResponse(String cacheKey) {
        return redisService.get(cacheKey)
                .map(value -> objectMapper.convertValue(value, new TypeReference<Map<String, Object>>() {}));
    }

    private String resultCacheKey(
            String mongoQueryType,
            Document queryDefinition,
            Document paginationFacet) {
        Document effectiveQuery = new Document("collection", ROOMMATE_COLLECTION)
                .append("mongoQueryType", mongoQueryType)
                .append("query", queryDefinition)
                .append("facet", paginationFacet);
        return RESULT_CACHE_PREFIX + mongoQueryType + ":" + Utils.sha256(effectiveQuery.toJson());
    }

    private String normalizeAddress(String address) {
        return buildSearchableString(address).trim();
    }

    private String buildSearchableString(String address) {
        return Arrays.stream(address.split("[,\\s]+"))
                .map(StreetAbbreviation::abbreviate)
                .filter(part -> !(part.trim().length() == 3 && part.contains("USA"))
                        && !(part.trim().length() == 5 && part.matches("\\d+")))
                .collect(Collectors.joining(" "));
    }

    private int resolveOffset(String nextToken) {
        if (nextToken == null) {
            return 0;
        }
        return Integer.parseInt(nextToken);
    }

    private double distanceInMeters(double distance) {
        return distance * METERS_PER_MILE;
    }

    private record Coordinate(double latitude, double longitude) implements java.io.Serializable {
        private GeoJsonPoint toPoint() {
            return new GeoJsonPoint(longitude, latitude);
        }
    }
}
