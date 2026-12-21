package com.roomies.api.model.external.google.results;

import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class Viewport {
    private Location northeast;
    private Location southwest;
}
