package com.roomies.api.repository.mongo;

import java.util.Optional;

import org.springframework.data.mongodb.repository.Query;

import com.roomies.api.model.RoommateRequest;

public interface RoommateRequestRepository extends DynamicMongoRepository<RoommateRequest,String> {
    
    @Query("{requesterId:?0}")
    Optional<RoommateRequest> findByRequesterId(String id);

    @Query("{requestedId:?0}")
    Optional<RoommateRequest> findByRequestedId(String id);
}
