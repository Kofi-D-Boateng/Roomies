package com.roomies.api.service;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@Slf4j
@Service
public class RedisService {
    private final RedisTemplate<String, Object> redisTemplate;

    // TODO: expand insertion arguments to allow configurable caching based on caller's needs
    public void insert(@NonNull String key, Object object, @NonNull Long expiration) {
        log.info("Saving object: {} to the redis for {} {}", object.getClass().getName(), expiration, TimeUnit.MINUTES);
        redisTemplate.opsForValue().set(key, object, expiration, TimeUnit.MINUTES);
        log.info("Object saved to cache");
    }
    // TODO: expand insertion arguments to allow configurable caching based on caller's needs
    public void insertAll(@NonNull Map<String, Object> cacheableItemMap, @NonNull Long expiration) {
        cacheableItemMap.forEach((key, object) -> {
            log.info("Saving object: {} to the redis", object.getClass().getName());
            redisTemplate.opsForValue().set(key, object, expiration, TimeUnit.MINUTES);
            log.info("Object saved to cache");
        });
    }

    public boolean exists(@NonNull String key) {
        return Objects.nonNull(redisTemplate.opsForValue().get(key));
    }

    public Optional<Object> get(@NonNull String key) {
        log.info("Retrieving roommate class for key: {}", key);
        Object redisObject = redisTemplate.opsForValue().get(key);
        if (redisObject != null) {
            log.info("Object retrieved for key: {}", key);
            return Optional.of(redisObject);
        }
        log.warn("Roommate not found for key: {}", key);
        return Optional.empty();
    }

    public void remove(@NonNull String key) {
        log.info("Removing object with key: {} from redis", key);
        redisTemplate.delete(key);
        log.info("Removed object from cache");
    }
}
