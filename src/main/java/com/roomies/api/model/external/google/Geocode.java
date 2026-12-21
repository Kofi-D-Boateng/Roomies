package com.roomies.api.model.external.google;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.roomies.api.model.external.google.results.Location;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Geocode(Location location) {}
