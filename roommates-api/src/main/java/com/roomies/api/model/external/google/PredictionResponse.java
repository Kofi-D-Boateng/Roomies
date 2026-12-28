package com.roomies.api.model.external.google;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PredictionResponse(List<Prediction> predictions, String status) {}
