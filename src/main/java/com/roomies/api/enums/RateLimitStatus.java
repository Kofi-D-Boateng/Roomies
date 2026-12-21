package com.roomies.api.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum RateLimitStatus {
    EXCEEDED_THRESHOLD("Exceeded Threshold"),
    ACCEPTABLE("Acceptable"),
    BLOCKED("Blocked"),
    NOT_FOUND("Not Found");

    private final String value;
}
