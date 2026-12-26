package com.roomies.api.service;

import org.apache.commons.lang3.tuple.Pair;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class ApiKeyManagementService {

    private static final long DEFAULT_EXPIRATION_TIME = 60 * 10; // 10 minutes
    private static final long DEFAULT_REFRESH_TOKEN_EXPIRATION = 60 * 60 * 24 * 90; // 90 days

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     *
     * @return a pair containing the access token and refresh token
     */
    public Pair<String, String> generateAccessAndRefreshToken(@NonNull String userId) {
        String accessToken = UUID.randomUUID().toString();
        String refreshToken = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(accessToken, "access:" + userId, DEFAULT_EXPIRATION_TIME, TimeUnit.SECONDS);
        redisTemplate.opsForValue().set(refreshToken, "refresh:" + userId, DEFAULT_REFRESH_TOKEN_EXPIRATION, TimeUnit.SECONDS);
        return Pair.of(accessToken,refreshToken);
    }

    /**
     *
     * @param key access token presented by the caller
     * @return the user id associated with a valid access token
     */
    public Optional<String> getUserIdForAccessToken(String key) {
        Object value = redisTemplate.opsForValue().get(key);
        if (!(value instanceof String tokenValue) || !tokenValue.startsWith("access:")) {
            return Optional.empty();
        }
        String userId = tokenValue.substring("access:".length());
        return userId.isBlank() ? Optional.empty() : Optional.of(userId);
    }

    /**
     *
     * @param key - the access token to be removed from the cache
     */
    public void removeApiKey(String key) {
        redisTemplate.delete(key);
    }

    /**
     *
     * @return String key - a new access token to use with the api
     */
    public String generateNewAccessKey(@NonNull String userId) {
        String accessToken = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(accessToken, "access:" + userId, DEFAULT_EXPIRATION_TIME, TimeUnit.SECONDS);
        return accessToken;
    }

}
