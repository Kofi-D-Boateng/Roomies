package com.roomies.api.repository.redis;

import com.roomies.api.model.Location;
import org.springframework.data.keyvalue.repository.KeyValueRepository;

public interface LocationRedisRepository extends KeyValueRepository<Location,String> {
}
