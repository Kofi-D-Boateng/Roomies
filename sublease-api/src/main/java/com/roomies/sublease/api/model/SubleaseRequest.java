package com.roomies.sublease.api.model;

import com.mongodb.lang.NonNull;

public record SubleaseRequest(@NonNull String requesterId, @NonNull String propertyId) {
}