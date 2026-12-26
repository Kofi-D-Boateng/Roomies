package com.roomies.api.model.external.google.results;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeocodingResult(List<Result> results, String status) {}
