package com.roomies.api.repository.mongo;

import com.roomies.api.model.Location;
import org.springframework.data.mongodb.repository.Query;
import java.util.List;
import java.util.Optional;

public interface LocationRepository extends DynamicMongoRepository<Location,String> {

    @Query("{ $and: [ { 'latitude': { $gte: ?0, $lte: ?1 } }, { 'longitude': { $gte: ?2, $lte: ?3 } } ] }")
    Optional<List<Location>> findLocationsWithinRange(double minLat, double maxLat, double minLon, double maxLon);
}
