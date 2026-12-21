package com.roomies.api.model.external.ip2location;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.HashSet;
import java.util.Set;

@Builder
@Data
public class GeolocationInformation {
    @JsonProperty("ip")
    private String ip;

    @JsonProperty("country_code")
    private String countryCode;

    @JsonProperty("country_name")
    private String countryName;

    @JsonProperty("region_name")
    private String regionName;

    @JsonProperty("city_name")
    private String cityName;

    @JsonProperty("latitude")
    private double latitude;

    @JsonProperty("longitude")
    private double longitude;

    @JsonProperty("zip_code")
    private String zipCode;

    @JsonProperty("time_zone")
    private String timeZone;

    @JsonProperty("asn")
    private String asn;

    @JsonProperty("as")
    private String as;

    @JsonProperty("is_proxy")
    private boolean isProxy;
    @Builder.Default
    private Set<String> userAgents = new HashSet<>();
    private Long blockedDate;
    private String reason;
}
