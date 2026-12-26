package com.roomies.api.repository.mongo;

import com.roomies.api.model.AccountValidation;
import org.springframework.data.mongodb.repository.Query;
import java.util.Optional;

public interface AccountValidationRepository extends DynamicMongoRepository<AccountValidation,String> {

    @Query("{verification_token: ?0}")
    Optional<AccountValidation> findVerificationToken(String token);
}
