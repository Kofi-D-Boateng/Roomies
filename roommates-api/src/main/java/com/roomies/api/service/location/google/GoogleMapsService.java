package com.roomies.api.service.location.google;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.enums.GoogleStatus;
import com.roomies.api.model.GenericAddressInformation;
import com.roomies.api.model.external.google.AddressResponse;
import com.roomies.api.model.external.google.Prediction;
import com.roomies.api.model.external.google.ValidationRequest;
import com.roomies.api.model.external.google.results.AddressComponent;
import com.roomies.api.model.external.google.results.GeocodingResult;
import com.roomies.api.model.external.google.results.Result;
import com.roomies.api.service.location.AddressMappingService;

import jakarta.annotation.PostConstruct;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Component
@ConditionalOnProperty(name = "com.roomies.maps.backedApi", havingValue = "google", matchIfMissing = true)
public class GoogleMapsService implements AddressMappingService {
    private final String baseUrl;
    private final String addressValidationUrl;
    private final String googleApiKey;
    private final ObjectMapper objectMapper;
    private final GoogleParser googleParser;
    private final OkHttpClient httpClient;

    public GoogleMapsService(
            @Value("${roomies.google.maps.base-url}") String baseUrl,
            @Value("${roomies.google.maps.address-validation-url}") String addressValidationUrl,
            @Value("${roomies.google.key}") String googleApiKey,
            ObjectMapper objectMapper,
            GoogleParser googleParser,
            OkHttpClient httpClient) {
        this.baseUrl = baseUrl;
        this.addressValidationUrl = addressValidationUrl;
        this.googleApiKey = googleApiKey;
        this.objectMapper = objectMapper;
        this.googleParser = googleParser;
        this.httpClient = httpClient;
    }

    @PostConstruct
    void init() {
        List.of(googleApiKey, baseUrl, addressValidationUrl).forEach(value -> {
            if(value == null || value.trim().isEmpty()){
                log.error("One or more required Google Maps API configuration values are missing... external requests to google will fail");
            }
        });
    }

    public Optional<AddressResponse> validateAddress(@NonNull ValidationRequest validationRequest) {
        return baseUrl(addressValidationUrl,"v1:validateAddress?")
                .map(builder -> builder.addQueryParameter("key",googleApiKey).build())
                .map(url -> {
                    String stringedJson;
                    try {
                        stringedJson = objectMapper.writeValueAsString(validationRequest);
                    } catch (JsonProcessingException exception) {
                        throw new IllegalStateException("Could not serialize Google address validation request", exception);
                    }
                    RequestBody requestBody = RequestBody.create(MediaType.parse("application/json"),stringedJson);
                    return new Request.Builder().url(url).post(requestBody).build();
                })
                .map(request -> {
                    try(Response response = httpClient.newCall(request).execute()){
                        if(response.isSuccessful() && response.body() != null){
                            return Optional.of(googleParser.parseAddressResponse(response.body().byteStream()));
                        }
                    }catch (IOException e){
                        log.error("There was an error with the request to google's api...");
                    }
                    return Optional.<AddressResponse>empty();
                })
                .orElse(Optional.empty());
    }

    public Optional<GeocodingResult> lookupAddressByName(@NonNull String address) {
        return baseUrl(baseUrl,"maps","api","geocode","json")
                .map(builder -> builder.addQueryParameter("key",googleApiKey)
                        .addQueryParameter("address",address)
                        .build())
                .map(url -> new Request.Builder().url(url).get().build())
                .map(request -> {
                    try(Response response = httpClient.newCall(request).execute()){
                        if(response.isSuccessful() && response.body() != null){
                            return Optional.ofNullable(googleParser.parseGeocodeResults(response.body().byteStream()));
                        }
                    }catch (IOException e){
                        log.error("There was an error with the request to google's api...");
                    }
                    return Optional.<GeocodingResult>empty();
                })
                .orElse(Optional.empty());
    }

    public Optional<GeocodingResult> lookupAddressByCoords(@NonNull Double longitude, @NonNull Double latitude) {
        return baseUrl(baseUrl,"maps","api","geocode","json")
                .map(builder -> builder.addQueryParameter("key",googleApiKey)
                        .addQueryParameter("latlng",latitude + "," + longitude)
                        .build())
                .map(url -> new Request.Builder().url(url).get().build())
                .map(request -> {
                    try(Response response = httpClient.newCall(request).execute()){
                        if(response.isSuccessful() && response.body() != null){
                            return Optional.ofNullable(googleParser.parseGeocodeResults(response.body().byteStream()));
                        }
                    }catch (IOException e){
                        log.error("There was an error with the request to google's api...");
                    }
                    return Optional.<GeocodingResult>empty();
                })
                .orElse(Optional.empty());
    }

    public List<Prediction> addressAutocompletion(String address) {
        log.info("Starting address completion for {} with google...",address);
        return baseUrl(baseUrl,"maps","api","place","autocomplete","json")
                .map(builder -> builder
                        .addQueryParameter("input",address)
                        .addQueryParameter("types","geocode")
                        .addQueryParameter("key",googleApiKey.trim())
                        .build())
                .map(url -> new Request.Builder().url(url).get().build())
                .map(request -> {
                    try(Response response = httpClient.newCall(request).execute()) {
                        if(response.isSuccessful() && response.body() != null){
                            return googleParser.parsePredictions(response.body().byteStream());
                        }
                    } catch (IOException e) {
                        log.error("There was an error with the request to google's api...");
                    }
                    return Collections.<Prediction>emptyList();
                })
                .orElse(Collections.emptyList());
    }

    private Optional<HttpUrl.Builder> baseUrl(@NonNull String base,String ... path){
        return Optional.ofNullable(HttpUrl.parse(base))
        .map(HttpUrl::newBuilder)
        .map(builder -> {
            for(String segment:path) builder.addPathSegment(segment);
            return builder;
        });
    }

    @Override
    public GenericAddressInformation mapAddress(String address) {
        return lookupAddressByName(address)
                .filter(result -> GoogleStatus.OK.getValue().equals(result.status()))
                .map(GeocodingResult::results)
                .filter(Objects::nonNull)
                .flatMap(results -> results.stream().filter(Objects::nonNull).findFirst())
                .map(this::mapResult)
                .orElseThrow(() -> new IllegalStateException("Could not map address with Google Maps API"));
    }

    @Override
    public List<String> getAutocompleteSuggestions(String partialAddress) {
        return addressAutocompletion(partialAddress).stream()
                .map(Prediction::description)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private GenericAddressInformation mapResult(Result result) {
        var geometry = result.geometry();
        var coordinates = geometry == null ? null : geometry.location();
        GeoJsonPoint geoPoint = coordinates == null
                ? null
                : new GeoJsonPoint(coordinates.longitude(), coordinates.latitude());
        var country = findComponent(result, "country");

        return new GenericAddressInformation(
                result.formattedAddress(),
                null,
                componentValue(result, "premise"),
                componentValue(result, "street_number"),
                componentValue(result, "route"),
                componentValue(result, "subpremise"),
                componentValue(result, "sublocality", "sublocality_level_1", "neighborhood"),
                componentValue(result, "administrative_area_level_2"),
                componentValue(result, "locality", "postal_town"),
                componentValue(result, "administrative_area_level_1"),
                componentValue(result, "postal_code"),
                country.map(AddressComponent::longName).orElse(null),
                country.map(AddressComponent::shortName).orElse(null),
                geoPoint);
    }

    private String componentValue(Result result, String... componentTypes) {
        return findComponent(result, componentTypes)
                .map(AddressComponent::longName)
                .orElse(null);
    }

    private Optional<AddressComponent> findComponent(Result result, String... componentTypes) {
        if (result.addressComponents() == null) {
            return Optional.empty();
        }
        Set<String> requestedTypes = Set.of(componentTypes);
        return result.addressComponents().stream()
                .filter(Objects::nonNull)
                .filter(component -> component.types() != null
                        && component.types().stream()
                                .anyMatch(type -> type != null && requestedTypes.contains(type)))
                .findFirst();
    }
}
