package com.roomies.api.model.request;

import lombok.NonNull;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(name = "RegistrationRequest", description = "Details required to register a user account")
public record RegistrationRequest(
        @Schema(description = "Account email address", example = "user@example.com", format = "email")
        @NonNull String email,
        @Schema(description = "Account password", format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NonNull String password,
        @Schema(description = "User's date of birth", example = "1990-01-15", format = "date")
        @NonNull LocalDate dateOfBirth,
        @Schema(description = "Government identification value")
        @NonNull String governmentIdentification,
        @Schema(description = "Account phone number", example = "12065550100")
        @NonNull Long phoneNumber) {
}
