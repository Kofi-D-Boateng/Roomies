package com.roomies.api.model.external.ip2location;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class GeolocationRequest {
    private String ip;
    private String format;
    private String countryCode;
}


