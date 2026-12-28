package com.roomies.api.model.external.google.results;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Result(
        @JsonProperty("address_components") List<AddressComponent> addressComponents,
        @JsonProperty("formatted_address") String formattedAddress,
        Geometry geometry) {}
