package com.roomies.api.repository.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
public interface DynamicMongoRepository<T, ID> extends MongoRepository<T, ID> {

}
