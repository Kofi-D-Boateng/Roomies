package com.roomies.api.model.external.google.results;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

public record Location(
        @JsonProperty("lat") @JsonAlias("latitude") double latitude,
        @JsonProperty("lng") @JsonAlias("longitude") double longitude) {}
