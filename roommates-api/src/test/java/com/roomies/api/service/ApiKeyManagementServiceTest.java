package com.roomies.api.service;

import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiKeyManagementServiceTest {

    private static final long ACCESS_TOKEN_EXPIRATION_SECONDS = 600L;
    private static final long REFRESH_TOKEN_EXPIRATION_SECONDS = 7_776_000L;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private ApiKeyManagementService apiKeyManagementService;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void generateAccessAndRefreshTokenStoresTokenTypeAndUserId() {
        Pair<String, String> tokens = apiKeyManagementService.generateAccessAndRefreshToken("user-123");

        verify(valueOperations).set(tokens.getLeft(), "access:user-123",
                ACCESS_TOKEN_EXPIRATION_SECONDS, TimeUnit.SECONDS);
        verify(valueOperations).set(tokens.getRight(), "refresh:user-123",
                REFRESH_TOKEN_EXPIRATION_SECONDS, TimeUnit.SECONDS);
    }

    @Test
    void accessTokenLookupRejectsRefreshTokens() {
        when(valueOperations.get("access-token")).thenReturn("access:user-123");
        when(valueOperations.get("refresh-token")).thenReturn("refresh:user-123");
        when(valueOperations.get("blank-user-token")).thenReturn("access: ");
        when(valueOperations.get("non-string-token")).thenReturn(123);

        assertEquals(Optional.of("user-123"),
                apiKeyManagementService.getUserIdForAccessToken("access-token"));
        assertEquals(Optional.empty(),
                apiKeyManagementService.getUserIdForAccessToken("refresh-token"));
        assertEquals(Optional.empty(),
                apiKeyManagementService.getUserIdForAccessToken("blank-user-token"));
        assertEquals(Optional.empty(),
                apiKeyManagementService.getUserIdForAccessToken("non-string-token"));
    }

    @Test
    void removesAccessTokenFromRedis() {
        apiKeyManagementService.removeApiKey("access-token");

        verify(redisTemplate).delete("access-token");
    }

    @Test
    void generateNewAccessTokenAssociatesItWithTheUser() {
        String accessToken = apiKeyManagementService.generateNewAccessKey("user-123");

        assertFalse(accessToken.isEmpty());
        verify(valueOperations).set(accessToken, "access:user-123",
                ACCESS_TOKEN_EXPIRATION_SECONDS, TimeUnit.SECONDS);
    }
}
