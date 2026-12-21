package com.roomies.api.repository.redis;

import com.roomies.api.model.RoommateRequest;
import org.springframework.data.keyvalue.repository.KeyValueRepository;

public interface RoommateRequestRedisRepository extends KeyValueRepository<RoommateRequest,String> {
}
