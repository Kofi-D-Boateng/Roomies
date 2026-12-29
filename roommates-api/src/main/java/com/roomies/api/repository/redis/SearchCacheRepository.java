package com.roomies.api.repository.redis;

import com.roomies.api.model.cache.SearchCacheEntry;
import org.springframework.data.keyvalue.repository.KeyValueRepository;

public interface SearchCacheRepository extends KeyValueRepository<SearchCacheEntry, String> {
}
