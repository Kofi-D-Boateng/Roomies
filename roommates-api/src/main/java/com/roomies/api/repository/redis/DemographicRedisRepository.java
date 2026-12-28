package com.roomies.api.repository.redis;

import com.roomies.api.model.Demographic;
import org.springframework.data.keyvalue.repository.KeyValueRepository;

public interface DemographicRedisRepository extends KeyValueRepository<Demographic,String> {
}
