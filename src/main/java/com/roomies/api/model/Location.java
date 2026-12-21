package com.roomies.api.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Location {
    private String formattedAddress;
    private List<String> addressLines;
    private String buildingName;
    private String streetNumber;
    private String street;
    private String unit;
    private String subLocality;
    private String subAdministrativeArea;
    private String locality;
    private String administrativeArea;
    private String postalCode;
    private String country;
    private String countryCode;
    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private GeoJsonPoint geoPoint;

    @Builder
    public Location(String formattedAddress,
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
                    GeoJsonPoint geoPoint) {
        this.formattedAddress = formattedAddress;
        this.addressLines = addressLines;
        this.buildingName = buildingName;
        this.streetNumber = streetNumber;
        this.street = street;
        this.unit = unit;
        this.subLocality = subLocality;
        this.subAdministrativeArea = subAdministrativeArea;
        this.locality = locality;
        this.administrativeArea = administrativeArea;
        this.postalCode = postalCode;
        this.country = country;
        this.countryCode = countryCode;
        this.geoPoint = geoPoint;
    }
}
