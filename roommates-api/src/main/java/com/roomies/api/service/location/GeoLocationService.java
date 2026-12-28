package com.roomies.api.service.location;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.model.external.ip2location.GeolocationInformation;
import com.roomies.api.model.external.ip2location.GeolocationRequest;
import jakarta.annotation.PostConstruct;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Component
public class GeoLocationService {

    private static final String GEOLOCATION_DOMAIN = "https://api.ip2location.io/?";
    private final String apiKey;
    private final ObjectMapper objectMapper;
    private final OkHttpClient httpClient;

    public GeoLocationService(
            @Value("${roomies.ip2location.key}") String apiKey,
            ObjectMapper objectMapper,
            OkHttpClient httpClient) {
        this.apiKey = apiKey;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }


    @PostConstruct
    void validateApiKeyIsPresent() {
        if (Objects.isNull(apiKey)) {
            throw new IllegalStateException("Geolocation key is not set");
        }
    }

    /**
     *
     * @param ip - The ip of the user making the request
     * @return Object - The object returned will be a map that should be cast to a map that can hold multiple types.
     */
    public Optional<GeolocationInformation> reverseLookup(@NonNull String ip) {
        GeolocationRequest geolocationRequest = GeolocationRequest.builder().ip(ip).format("json").build();
        String query = String.format("key=%s&ip=%s&format=%s", apiKey, geolocationRequest.getIp(), geolocationRequest.getFormat());
        String url = GEOLOCATION_DOMAIN + query;
        Request httpRequest = new Request.Builder().url(url).get().build();

        try (Response response = httpClient.newCall(httpRequest).execute()) {
            if (response.isSuccessful() && Objects.nonNull(response.body())) {
                return Optional.ofNullable(objectMapper.readValue(response.body().byteStream(), GeolocationInformation.class));
            } else {
                return Optional.empty();
            }
        } catch (IOException e) {
            log.trace("Error was catch when performing API call.... ");
            return Optional.empty();
        }
    }

    public boolean apiKeyIsSet() {
        return apiKey != null && !apiKey.trim().isEmpty();
    }
}
