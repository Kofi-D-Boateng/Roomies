package com.roomies.api.model.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(name = "SearchRequest", description = "Criteria and pagination for roommate search")
public record SearchRequest(@Schema(description = "Address to match or geocode", example = "Seattle, WA")
                            @NotBlank(message = "address is required")
                            @Size(max = 300, message = "address must be at most 300 characters")
                            String address,
                            @Schema(description = "Preferred availability date filter")
                            Long availabilityDate,
                            @Schema(description = "Maximum rent the user is willing to pay", example = "2000")
                            Double maximumPayableRent,
                            @Schema(description = "Minimum rent the user is willing to pay", example = "800")
                            Double minimumPayableRent,
                            @Schema(description = "Maximum search radius in miles", example = "25")
                            @NotNull(message = "distance is required")
                            @Positive(message = "distance must be positive")
                            Double distance,
                            @Schema(description = "Latitude in decimal degrees", example = "47.6062")
                            @DecimalMin(value = "-90.0", message = "latitude must be at least -90")
                            @DecimalMax(value = "90.0", message = "latitude must be at most 90")
                            Double latitude,
                            @Schema(description = "Longitude in decimal degrees", example = "-122.3321")
                            @DecimalMin(value = "-180.0", message = "longitude must be at least -180")
                            @DecimalMax(value = "180.0", message = "longitude must be at most 180")
                            Double longitude,
                            @Schema(description = "Offset token returned by the preceding page")
                            @Pattern(regexp = "0|[1-9][0-9]{0,8}", message = "nextToken must be a valid offset token")
                            String nextToken,
                            @Schema(description = "Number of profiles per page", example = "20")
                            @Min(value = 1, message = "pageSize must be at least 1")
                            @Max(value = MAX_PAGE_SIZE, message = "pageSize must be at most 100")
                            Integer pageSize) {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    public SearchRequest {
        if (pageSize == null) {
            pageSize = DEFAULT_PAGE_SIZE;
        }
    }

    @AssertTrue(message = "latitude and longitude must be provided together")
    @JsonIgnore
    @Schema(hidden = true)
    public boolean isCoordinatePairValid() {
        return (latitude == null) == (longitude == null);
    }
}
