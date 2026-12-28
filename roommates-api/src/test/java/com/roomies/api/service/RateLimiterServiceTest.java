package com.roomies.api.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimiterServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @InjectMocks
    private RateLimiterService service;

    @Test
    @SuppressWarnings("unchecked")
    void allowsFifteenRequestsAndRejectsTheNextRequest() {
        AtomicLong requestCount = new AtomicLong();
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any()))
                .thenAnswer(invocation -> requestCount.incrementAndGet());

        for (int request = 0; request < RateLimiterService.MAX_REQUESTS; request++) {
            assertTrue(service.checkRequest("192.0.2.1").allowed());
        }

        assertFalse(service.checkRequest("192.0.2.1").allowed());
    }

    @Test
    @SuppressWarnings("unchecked")
    void failsExplicitlyWhenRedisDoesNotReturnACounter() {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any())).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> service.checkRequest("192.0.2.2"));
    }
}
