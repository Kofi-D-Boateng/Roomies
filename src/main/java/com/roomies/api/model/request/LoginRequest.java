package com.roomies.api.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.NonNull;

@Schema(name = "LoginRequest", description = "Credentials used to authenticate a user")
public record LoginRequest(@Schema(description = "Account email address", example = "user@example.com", format = "email")
                           @NonNull
                           String email,
                           @Schema(description = "Account password", format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
                           @NonNull
                           String password,
                           @Schema(description = "Account phone number", example = "12065550100")
                           @NonNull
                           Long phoneNumber) {
}
