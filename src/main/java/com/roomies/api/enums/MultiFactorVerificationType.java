package com.roomies.api.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum MultiFactorVerificationType {
    SMS("SMS"),
    EMAIL("Email");

    private final String value;
}
