package com.roomies.api.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum Unit {
    METRIC("Metric"),
    IMPERIAL("Imperial");

    private final String value;
}
