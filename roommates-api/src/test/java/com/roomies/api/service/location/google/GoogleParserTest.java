package com.roomies.api.service.location.google;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.model.external.google.AddressResponse;
import com.roomies.api.model.external.google.results.GeocodingResult;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GoogleParserTest {
    private final GoogleParser googleParser = new GoogleParser(new ObjectMapper());

    @Test
    void parsesGoogleValidationResponseFromItsResultEnvelope() throws Exception {
        String response = """
                {
                  "result": {
                    "verdict": {"addressComplete": true},
                    "address": {
                      "formattedAddress": "1600 Amphitheatre Pkwy, Mountain View, CA 94043, USA",
                      "postalAddress": {
                        "regionCode": "US",
                        "locality": "Mountain View",
                        "administrativeArea": "CA",
                        "postalCode": "94043",
                        "addressLines": ["1600 Amphitheatre Pkwy"]
                      },
                      "addressComponents": [{
                        "componentName": {"text": "Amphitheatre Pkwy"},
                        "componentType": "route",
                        "confirmationLevel": "CONFIRMED"
                      }]
                    },
                    "geocode": {
                      "location": {"latitude": 37.422, "longitude": -122.084},
                      "placeId": "example-place"
                    }
                  },
                  "responseId": "example-response"
                }
                """;

        AddressResponse parsedResponse = googleParser.parseAddressResponse(input(response));

        assertEquals("Mountain View", parsedResponse.result().address().postalAddress().locality());
        assertEquals("route", parsedResponse.result().address().addressComponents().get(0).componentType());
        assertEquals(-122.084, parsedResponse.result().geocode().location().longitude(), 0.000001);
    }

    @Test
    void parsesGoogleGeocodingComponentsAndCoordinates() throws Exception {
        String response = """
                {
                  "results": [{
                    "address_components": [{
                      "long_name": "Paris",
                      "short_name": "Paris",
                      "types": ["locality", "political"]
                    }],
                    "formatted_address": "Paris, France",
                    "geometry": {
                      "location": {"lat": 48.8566, "lng": 2.3522},
                      "location_type": "APPROXIMATE"
                    }
                  }],
                  "status": "OK"
                }
                """;

        GeocodingResult parsed = googleParser.parseGeocodeResults(input(response));

        assertEquals("Paris", parsed.results().get(0).addressComponents().get(0).longName());
        assertEquals(2.3522, parsed.results().get(0).geometry().location().longitude(), 0.000001);
    }

    @Test
    void parsesAutocompleteDescriptionsFromProviderResponse() throws Exception {
        String response = """
                {
                  "predictions": [{
                    "description": "Paris, France",
                    "place_id": "provider-id",
                    "types": ["locality", "political"]
                  }],
                  "status": "OK"
                }
                """;

        var parsed = googleParser.parsePredictions(input(response));

        assertEquals("Paris, France", parsed.get(0).description());
    }

    private ByteArrayInputStream input(String value) {
        return new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8));
    }
}
