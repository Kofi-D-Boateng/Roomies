package com.roomies.api.model.message;

import com.mongodb.lang.NonNull;
import com.roomies.api.enums.RequestStatus;

public record UpdateRoommateRequestMessage(@NonNull String requestedId, @NonNull RequestStatus requestStatus) {
    
}
