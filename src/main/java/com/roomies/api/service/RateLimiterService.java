package com.roomies.api.service;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import com.roomies.api.model.response.RateLimitDecision;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RateLimiterService {

    public static final long MAX_REQUESTS = 15L;
    public static final long WINDOW_SECONDS = 5L;
    private static final String RATE_LIMIT_KEY_PREFIX = "api:rate-limit:";
    private static final RedisScript<Long> INCREMENT_AND_SET_EXPIRATION = new DefaultRedisScript<>(
            "local count = redis.call('INCR', KEYS[1]); "
                    + "if count == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]); end; "
                    + "return count;",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    public RateLimitDecision checkRequest(@NonNull String clientIp) {
        long currentSecond = Instant.now().getEpochSecond();
        long window = currentSecond / WINDOW_SECONDS;
        String key = RATE_LIMIT_KEY_PREFIX + clientIp + ":" + window;
        Long requestCount = redisTemplate.execute(
                INCREMENT_AND_SET_EXPIRATION,
                List.of(key),
                String.valueOf(WINDOW_SECONDS));

        if (requestCount == null) {
            throw new IllegalStateException("Redis did not return a rate-limit counter");
        }
        long retryAfterSeconds = WINDOW_SECONDS - currentSecond % WINDOW_SECONDS;
        return new RateLimitDecision(requestCount <= MAX_REQUESTS, retryAfterSeconds);
    }
}
