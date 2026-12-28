package com.roomies.api.model.response;

import com.roomies.api.model.Roommate;

import lombok.NonNull;

public record AuthenticationResponse(@NonNull Roommate roommate,
                                     @NonNull String accessToken,
                                     @NonNull String refreshToken) {
}
