package com.roomies.sublease.api.enums;

public enum AvailabilityStatus {
    AVAILABLE,
    PENDING,
    BOOKED,
    // Unavailable marks a room as not available for booking. Rooms left in this
    // state will be removed from the database after a certain period of time.
    // This is to prevent users from creating rooms that are not available for
    // booking and taking up space in the database.
    UNAVAILABLE
}
