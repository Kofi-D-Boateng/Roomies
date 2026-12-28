package com.roomies.api.repository.redis;

import com.roomies.api.model.Preference;
import org.springframework.data.keyvalue.repository.KeyValueRepository;

public interface PreferenceRedisRepository extends KeyValueRepository<Preference,String> {
}
