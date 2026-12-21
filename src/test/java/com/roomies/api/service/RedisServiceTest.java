package com.roomies.api.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisServiceTest {
    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;
    @InjectMocks
    private RedisService redisService;

    @Test
    void insertsSingleAndMultipleValuesWithExpiration() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        Object value = new Object();
        redisService.insert("one", value, 5L);
        redisService.insertAll(Map.of("two", value, "three", value), 7L);

        verify(valueOperations).set("one", value, 5L, TimeUnit.MINUTES);
        verify(valueOperations).set("two", value, 7L, TimeUnit.MINUTES);
        verify(valueOperations).set("three", value, 7L, TimeUnit.MINUTES);
    }

    @Test
    void returnsCachedValuesAndRemovesKeys() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("present")).thenReturn("cached");
        when(valueOperations.get("missing")).thenReturn(null);

        assertTrue(redisService.exists("present"));
        assertFalse(redisService.exists("missing"));
        assertEquals(Optional.of("cached"), redisService.get("present"));
        assertEquals(Optional.empty(), redisService.get("missing"));

        redisService.remove("present");
        verify(redisTemplate).delete("present");
    }
}
