package com.roomies.api.model.external.google;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Address(
        String formattedAddress,
        PostalAddress postalAddress,
        List<AddressComponent> addressComponents) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PostalAddress(
            String regionCode,
            String languageCode,
            String administrativeArea,
            String locality,
            String sublocality,
            String postalCode,
            List<String> addressLines) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AddressComponent(ComponentName componentName, String componentType) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ComponentName(String text) {}
}
