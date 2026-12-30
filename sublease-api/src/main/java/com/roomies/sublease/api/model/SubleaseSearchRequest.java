package com.roomies.sublease.api.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.mongodb.lang.NonNull;
import com.roomies.sublease.api.enums.AvailabilityStatus;

public record SubleaseSearchRequest(
        String location,
        @NonNull AvailabilityStatus status,
        @NonNull LocalDate startDate,
        LocalDate endDate,
        @NonNull BigDecimal minPrice,
        BigDecimal maxPrice) {

}
