package com.roomies.api.repository.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface DynamicMongoRepository<T, ID> extends MongoRepository<T, ID> {

}
