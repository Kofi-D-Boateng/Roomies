package com.roomies.api.model.request;

import lombok.NonNull;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "BlockRequest", description = "Details for blocking another user")
public record BlockRequest(
        @Schema(description = "ID of the user to block")
        @NonNull String blockedId,
        @Schema(description = "Reason for the block")
        @NonNull String reason) {
}
