package com.roomies.api.model.cache;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;

@Data
@NoArgsConstructor
@AllArgsConstructor
@RedisHash("roomies:search")
public class SearchCacheEntry {
    @Id
    private String id;

    private String payload;

    @TimeToLive
    private Long ttlSeconds;
}
