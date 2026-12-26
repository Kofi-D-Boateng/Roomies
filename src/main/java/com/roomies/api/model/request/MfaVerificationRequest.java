package com.roomies.api.model.request;

import lombok.NonNull;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "MfaVerificationRequest", description = "Challenge details used to complete multi-factor authentication")
public record MfaVerificationRequest(
        @Schema(description = "Identifier returned when the MFA challenge was created")
        @NonNull String challengeId,
        @Schema(description = "One-time verification code", example = "123456")
        @NonNull String verificationCode) {
}
