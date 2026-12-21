package com.roomies.api.service.location.google;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.enums.GoogleStatus;
import com.roomies.api.model.GenericAddressInformation;
import com.roomies.api.model.external.google.Prediction;
import com.roomies.api.model.external.google.results.AddressComponent;
import com.roomies.api.model.external.google.results.GeocodingResult;
import com.roomies.api.model.external.google.results.Geometry;
import com.roomies.api.model.external.google.results.Location;
import com.roomies.api.model.external.google.results.Result;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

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

    private AddressComponent component(String value, String type) {
        return new AddressComponent(value, null, List.of(type));
    }

    private AddressComponent countryComponent() {
        return new AddressComponent("United Kingdom", "GB", List.of("country", "political"));
    }
}
