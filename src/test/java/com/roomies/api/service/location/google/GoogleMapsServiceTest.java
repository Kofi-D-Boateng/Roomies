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
import com.roomies.api.model.external.google.results.Geometry;
import com.roomies.api.model.external.google.results.Location;
import com.roomies.api.model.external.google.results.Result;
import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GoogleMapsServiceTest {

    @Test
    void mapsProviderComponentsToGenericAddressInformation() {
        GoogleMapsService service = spy(createService());
        Result googleResult = new Result(
                List.of(
                        component("7", "street_number"),
                        component("Example Road", "route"),
                        component("The Old House", "premise"),
                        component("Flat 4", "subpremise"),
                        component("London", "locality"),
                        component("Westminster", "administrative_area_level_2"),
                        component("England", "administrative_area_level_1"),
                        component("SW1A 1AA", "postal_code"),
                        countryComponent()),
                "7 Example Road, London, SW1A 1AA, United Kingdom",
                new Geometry(new Location(51.5, -0.12)));
        doReturn(Optional.of(new GeocodingResult(List.of(googleResult), GoogleStatus.OK.getValue())))
                .when(service).lookupAddressByName("7 Example Road, London");

        GenericAddressInformation mapped = service.mapAddress("7 Example Road, London");

        assertEquals("The Old House", mapped.buildingName());
        assertEquals("7", mapped.streetNumber());
        assertEquals("Example Road", mapped.street());
        assertEquals("Flat 4", mapped.unit());
        assertEquals("London", mapped.locality());
        assertEquals("Westminster", mapped.subAdministrativeArea());
        assertEquals("England", mapped.administrativeArea());
        assertEquals("United Kingdom", mapped.country());
        assertEquals("GB", mapped.countryCode());
        assertEquals(-0.12, mapped.geoPoint().getX(), 0.000001);
        assertEquals(51.5, mapped.geoPoint().getY(), 0.000001);
    }

    @Test
    void autocompleteReturnsProviderNeutralSuggestionStrings() {
        GoogleMapsService service = spy(createService());
        doReturn(List.of(new Prediction("London, UK")))
                .when(service).addressAutocompletion("Lon");

        assertEquals(List.of("London, UK"), service.getAutocompleteSuggestions("Lon"));
    }

    @Test
    void issuesValidationAndGeocodeRequestsAndParsesSuccessfulResponses() throws Exception {
        ObjectMapper mapper = mock(ObjectMapper.class);
        when(mapper.writeValueAsString(any())).thenReturn("{}");
        GoogleParser parser = mock(GoogleParser.class);
        AddressResponse addressResponse = new AddressResponse(null);
        GeocodingResult geocodingResult = new GeocodingResult(List.of(), "OK");
        when(parser.parseAddressResponse(any())).thenReturn(addressResponse);
        when(parser.parseGeocodeResults(any())).thenReturn(geocodingResult);
        OkHttpClient client = mock(OkHttpClient.class);
        Call call = mock(Call.class);
        when(client.newCall(any(Request.class))).thenReturn(call);
        when(call.execute()).thenReturn(response(200, "{}"), response(200, "{}"), response(200, "{}"));
        GoogleMapsService service = createService(mapper, parser, client);

        assertEquals(Optional.of(addressResponse), service.validateAddress(new ValidationRequest(null)));
        assertEquals(Optional.of(geocodingResult), service.lookupAddressByName("Seattle, WA"));
        assertEquals(Optional.of(geocodingResult), service.lookupAddressByCoords(-122.3, 47.6));

        verify(mapper).writeValueAsString(any(ValidationRequest.class));
        verify(parser).parseAddressResponse(any());
        verify(parser, org.mockito.Mockito.times(2)).parseGeocodeResults(any());
    }

    @Test
    void autocompleteUsesProviderParserAndReturnsEmptyForInvalidUrl() throws Exception {
        GoogleParser parser = mock(GoogleParser.class);
        when(parser.parsePredictions(any())).thenReturn(List.of(new Prediction("Seattle"), new Prediction("Seattle")));
        OkHttpClient client = mock(OkHttpClient.class);
        Call call = mock(Call.class);
        when(client.newCall(any(Request.class))).thenReturn(call);
        when(call.execute()).thenReturn(response(200, "[]"));
        GoogleMapsService service = createService(new ObjectMapper(), parser, client);

        assertEquals(List.of(new Prediction("Seattle"), new Prediction("Seattle")),
                service.addressAutocompletion("Sea"));

        GoogleMapsService invalid = createService("not a url", "not a url", "key", parser, client);
        assertTrue(invalid.addressAutocompletion("Sea").isEmpty());
    }

    @Test
    void handlesHttpAndNetworkFailuresAndRejectsUnmappableAddresses() throws Exception {
        GoogleParser parser = mock(GoogleParser.class);
        OkHttpClient client = mock(OkHttpClient.class);
        Call call = mock(Call.class);
        when(client.newCall(any(Request.class))).thenReturn(call);
        when(call.execute()).thenReturn(response(500, "{}"));
        GoogleMapsService service = createService(new ObjectMapper(), parser, client);

        assertTrue(service.lookupAddressByName("Seattle").isEmpty());
        when(call.execute()).thenThrow(new IOException("network unavailable"));
        assertTrue(service.lookupAddressByCoords(1.0, 2.0).isEmpty());
        assertThrows(IllegalStateException.class, () -> service.mapAddress("invalid"));
    }

    @Test
    void returnsEmptyForInvalidBaseUrlAndOmitsNullAutocompleteDescriptions() throws Exception {
        GoogleParser parser = mock(GoogleParser.class);
        when(parser.parsePredictions(any()))
                .thenReturn(List.of(new Prediction(null), new Prediction("Seattle")));
        OkHttpClient client = mock(OkHttpClient.class);
        Call call = mock(Call.class);
        when(client.newCall(any(Request.class))).thenReturn(call);
        when(call.execute()).thenReturn(response(200, "[]"));
        GoogleMapsService service = createService(new ObjectMapper(), parser, client);

        assertEquals(List.of("Seattle"), service.getAutocompleteSuggestions("Sea"));

        GoogleMapsService invalid = createService("not a url", "not a url", "key", parser, client);
        assertTrue(invalid.lookupAddressByName("Seattle").isEmpty());
        assertTrue(invalid.validateAddress(new ValidationRequest(null)).isEmpty());
    }

    @Test
    void handlesValidationSerializationFailureAndMissingBodies() throws Exception {
        ObjectMapper mapper = mock(ObjectMapper.class);
        when(mapper.writeValueAsString(any(ValidationRequest.class)))
                .thenThrow(new JsonProcessingException("invalid request") {});
        GoogleParser parser = mock(GoogleParser.class);
        OkHttpClient client = mock(OkHttpClient.class);
        Call call = mock(Call.class);
        when(client.newCall(any(Request.class))).thenReturn(call);
        Response responseWithoutBody = mock(Response.class);
        when(responseWithoutBody.isSuccessful()).thenReturn(true);
        when(responseWithoutBody.body()).thenReturn(null);
        when(call.execute()).thenReturn(responseWithoutBody, response(503, "{}"));
        GoogleMapsService service = createService(mapper, parser, client);

        assertThrows(IllegalStateException.class, () -> service.validateAddress(new ValidationRequest(null)));
        assertTrue(service.lookupAddressByName("Seattle").isEmpty());
        assertTrue(service.addressAutocompletion("Sea").isEmpty());
    }

    @Test
    void toleratesIncompleteConfigurationAndAddressResults() {
        GoogleParser parser = mock(GoogleParser.class);
        GoogleMapsService incomplete = createService(" ", " ", " ", parser, new OkHttpClient());
        incomplete.init();

        GoogleMapsService service = spy(createService());
        doReturn(Optional.of(new GeocodingResult(
                List.of(new Result(null, "address", null)), "OK")))
                .when(service).lookupAddressByName("address");
        GenericAddressInformation mapped = service.mapAddress("address");
        assertEquals("address", mapped.formattedAddress());
        assertNull(mapped.geoPoint());

        doReturn(Optional.of(new GeocodingResult(List.of(), "ZERO_RESULTS")))
                .when(service).lookupAddressByName("missing");
        assertThrows(IllegalStateException.class, () -> service.mapAddress("missing"));
    }

    @Test
    void returnsEmptyResultsWhenProviderCallsFailWithIoErrors() throws Exception {
        ObjectMapper mapper = mock(ObjectMapper.class);
        when(mapper.writeValueAsString(any(ValidationRequest.class))).thenReturn("{}");
        GoogleParser parser = mock(GoogleParser.class);
        OkHttpClient client = mock(OkHttpClient.class);
        Call call = mock(Call.class);
        when(client.newCall(any(Request.class))).thenReturn(call);
        when(call.execute()).thenThrow(new IOException("network unavailable"));
        GoogleMapsService service = createService(mapper, parser, client);

        assertTrue(service.validateAddress(new ValidationRequest(null)).isEmpty());
        assertTrue(service.lookupAddressByName("Seattle").isEmpty());
        assertTrue(service.lookupAddressByCoords(1.0, 2.0).isEmpty());
        assertTrue(service.addressAutocompletion("Sea").isEmpty());
    }

    private GoogleMapsService createService() {
        ObjectMapper objectMapper = new ObjectMapper();
        return new GoogleMapsService(
                "https://maps.googleapis.com",
                "https://addressvalidation.googleapis.com",
                "test-key",
                objectMapper,
                new GoogleParser(objectMapper),
                new okhttp3.OkHttpClient());
    }

    private GoogleMapsService createService(ObjectMapper mapper, GoogleParser parser, OkHttpClient client) {
        return createService(
                "https://maps.googleapis.com",
                "https://addressvalidation.googleapis.com",
                "test-key",
                mapper,
                parser,
                client);
    }

    private GoogleMapsService createService(
            String baseUrl,
            String validationUrl,
            String apiKey,
            GoogleParser parser,
            OkHttpClient client) {
        return createService(baseUrl, validationUrl, apiKey, new ObjectMapper(), parser, client);
    }

    private GoogleMapsService createService(
            String baseUrl,
            String validationUrl,
            String apiKey,
            ObjectMapper mapper,
            GoogleParser parser,
            OkHttpClient client) {
        return new GoogleMapsService(baseUrl, validationUrl, apiKey, mapper, parser, client);
    }

    private Response response(int status, String body) {
        return new Response.Builder()
                .request(new Request.Builder().url("https://example.com").build())
                .protocol(Protocol.HTTP_1_1)
                .code(status)
                .message("response")
                .body(body == null ? null : ResponseBody.create(okhttp3.MediaType.parse("application/json"), body))
                .build();
    }

    private AddressComponent component(String value, String type) {
        return new AddressComponent(value, null, List.of(type));
    }

    private AddressComponent countryComponent() {
        return new AddressComponent("United Kingdom", "GB", List.of("country", "political"));
    }
}
