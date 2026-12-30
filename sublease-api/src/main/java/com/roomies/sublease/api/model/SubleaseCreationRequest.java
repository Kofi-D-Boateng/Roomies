package com.roomies.sublease.api.model;

import java.time.LocalDate;

import com.mongodb.lang.NonNull;

public record SubleaseCreationRequest(@NonNull String userId, @NonNull LocalDate startDate,
        @NonNull LocalDate endDate) {
}
