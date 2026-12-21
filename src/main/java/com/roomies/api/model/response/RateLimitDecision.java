package com.roomies.api.model.response;

public record RateLimitDecision(boolean allowed, long retryAfterSeconds) {
}
