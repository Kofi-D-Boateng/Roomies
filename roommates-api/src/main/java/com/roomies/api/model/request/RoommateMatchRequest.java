package com.roomies.api.model.request;

import com.roomies.api.enums.RequestStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.NonNull;

@Builder
@Schema(name = "RoommateMatchRequest", description = "Roommate match request and response details")
public record RoommateMatchRequest(
        @Schema(description = "ID of the user submitting the request")
        @NonNull String userId,
        @Schema(description = "ID of the requested roommate")
        @NonNull String requestedRoommateId,
        @Schema(description = "Optional message accompanying the request")
        String message,
        @Schema(description = "Current request status")
        @NonNull RequestStatus status) {}
