package com.roomies.api.model;

import org.springframework.data.mongodb.core.geo.GeoJsonPoint;

import java.util.List;

public record GenericAddressInformation(
    String formattedAddress,
    List<String> addressLines,
    String buildingName,
    String streetNumber,
    String street,
    String unit,
    String subLocality,
    String subAdministrativeArea,
    String locality,
    String administrativeArea,
    String postalCode,
    String country,
    String countryCode,
    GeoJsonPoint geoPoint) {}
