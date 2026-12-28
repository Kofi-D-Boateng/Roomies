package com.roomies.api.repository.redis;

import com.roomies.api.model.Roommate;
import org.springframework.data.keyvalue.repository.KeyValueRepository;

public interface RoommateRedisRepository extends KeyValueRepository<Roommate, String> {
}
