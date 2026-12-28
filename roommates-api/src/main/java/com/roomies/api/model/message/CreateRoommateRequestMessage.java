package com.roomies.api.model.message;

import com.mongodb.lang.NonNull;

public record CreateRoommateRequestMessage(@NonNull String requestedId, @NonNull String requstingId, String message) {
    
}
