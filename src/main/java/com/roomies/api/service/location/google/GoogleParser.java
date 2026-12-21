package com.roomies.api.service.location.google;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.model.external.google.AddressResponse;
import com.roomies.api.model.external.google.Prediction;
import com.roomies.api.model.external.google.PredictionResponse;
import com.roomies.api.model.external.google.results.GeocodingResult;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class GoogleParser {

    private final ObjectMapper objectMapper;

    public List<Prediction> parsePredictions(InputStream inputStream) throws IOException {
        log.info("Request was successful.... beginning mapping to proper class....");
        PredictionResponse predictionResponse = objectMapper.readValue(inputStream, PredictionResponse.class);
        return predictionResponse.predictions();
    }

    public AddressResponse parseAddressResponse(InputStream inputStream) throws IOException {
        log.info("Request was successful.... beginning mapping to proper class....");
        return objectMapper.readValue(inputStream, AddressResponse.class);
    }

    public GeocodingResult parseGeocodeResults(InputStream inputStream) throws IOException {
        log.info("Request was successful.... beginning mapping to proper class....");
        return objectMapper.readValue(inputStream, GeocodingResult.class);
    }
}
