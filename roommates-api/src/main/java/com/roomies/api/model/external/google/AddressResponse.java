package com.roomies.api.model.external.google;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AddressResponse(ValidationResult result) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ValidationResult(Address address, Geocode geocode) {}
}
