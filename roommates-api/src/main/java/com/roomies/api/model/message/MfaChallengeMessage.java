package com.roomies.api.model.message;

public record MfaChallengeMessage(String challengeId, String userId, String verificationCode) {
}
