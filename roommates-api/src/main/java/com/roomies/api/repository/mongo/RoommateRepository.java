package com.roomies.api.repository.mongo;

import com.roomies.api.model.Roommate;
import com.roomies.api.model.external.ip2location.GeolocationInformation;

import org.springframework.data.mongodb.repository.Query;
import java.util.Collection;
import java.util.Optional;

public interface RoommateRepository extends DynamicMongoRepository<Roommate, String> {
    Optional<Roommate> findByEmail(String email);
    Optional<Roommate> findRoommateByEmailOrSocialSecurityHash(String email,String uniqueIdHash);
    @Query("{ $or: [{ 'email': ?0 }, { 'phone_number': ?1 } ,{ 'social_security': ?2 } ] }")
    Optional<Roommate> findRoommateBy(String email,Long phoneNumber,String uniqueIdHash);
    @Query("{ip:?0}")
    Optional<GeolocationInformation> findByIp(String ip);
    @Query("{ 'geolocationInformation.blockedDate': {$exists: true} }")
    Collection<GeolocationInformation> findBlockedIps();
    // TODO: Add query so we save this information to the correct user in our database
    void save(GeolocationInformation geolocationInformation);
}
