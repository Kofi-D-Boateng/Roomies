package com.roomies.api.model.external.google.results;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AddressComponent(
        @JsonProperty("long_name") String longName,
        @JsonProperty("short_name") String shortName,
        List<String> types) {}
