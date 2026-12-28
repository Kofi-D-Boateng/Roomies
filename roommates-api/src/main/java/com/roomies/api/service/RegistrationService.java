package com.roomies.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.configuration.kafka.KafkaTopicsProperties;
import com.roomies.api.enums.ServiceResponse;
import com.roomies.api.model.AccountValidation;
import com.roomies.api.model.request.RegistrationRequest;
import com.roomies.api.model.Demographic;
import com.roomies.api.model.Location;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.SideEffect;
import com.roomies.api.repository.mongo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistrationService {

    private static final Long VALIDATION_PERIOD = 10L;

    private final RoommateRepository roommateRepository;

    private final AccountValidationRepository accountValidationRepository;

    private final DemographicRepository demographicRepository;

    private final LocationRepository locationRepository;

    private final ObjectMapper objectMapper;

    private final MessageBroker messageBroker;
    private final BCryptPasswordEncoder hashEncoder;

    private final KafkaTopicsProperties kafkaTopics;

    public record Message(String token, Long validationPeriod) {}

    public ServiceResponse registerNewUser(RegistrationRequest request) {
        String uniqueIdHash = hashEncoder.encode(request.governmentIdentification());
        Optional<Roommate> optionalRoommate = roommateRepository.findByEmail(request.email());

        if(optionalRoommate.isPresent()){
            return ServiceResponse.FAULTY_IDENTIFIERS;
        }

        Roommate roommate = Roommate.builder()
                .email(request.email())
                .password(hashEncoder.encode(request.password()))
                .socialSecurity(uniqueIdHash)
                .phoneNumber(request.phoneNumber())
                .dateOfBirth(request.dateOfBirth())
                .demographics(Demographic.builder().build())
                .location(Location.builder().build())
                .authorized(false)
                .mfaActive(false)
                .build();

        generateVerificationTokenAndSendEmail(roommate);
        return ServiceResponse.SUCCESSFUL;
    }

    private void generateVerificationTokenAndSendEmail(Roommate roommate) {
        /*
            TODO simplify method to only focus on sending verification token. Saving of the data should either be done
            as an event or in caller method.
         */

        String token = UUID.randomUUID().toString();
        AccountValidation validation = new AccountValidation();

        validation.setVerificationToken(token);
        validation.setValidFor(LocalDateTime.now().plusMinutes(VALIDATION_PERIOD).toEpochSecond(ZoneOffset.UTC));

        demographicRepository.save(roommate.getDemographics());
        locationRepository.save(roommate.getLocation());

        roommateRepository.save(roommate);
        validation.setUserId(roommate.getId());
        accountValidationRepository.save(validation);

        log.info("Saved New User {} and generated token {} to database... Sending token to be emailed for verification",roommate.getEmail(),token);
        String message;
        try {
            message = objectMapper.writeValueAsString(new Message(token, VALIDATION_PERIOD));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize email verification message", exception);
        }
        messageBroker.produceSideEffectMessage(
                new SideEffect<>(token, message, Message.class), kafkaTopics.emailVerification());
        log.info("Successfully sent token to {} channel to for registration", kafkaTopics.emailVerification());

    }

    public ServiceResponse verification(String verificationToken) {
        Optional<AccountValidation> accountValidation = accountValidationRepository.findVerificationToken(verificationToken);
        if(accountValidation.isEmpty()){
            log.warn("Token: {} was not present in the database",verificationToken);
            return ServiceResponse.FAULTY_TOKEN;
        }
        AccountValidation validation = accountValidation.get();
        Roommate roommate = roommateRepository.findById(validation.getUserId())
                .orElseThrow(() -> new IllegalStateException("Validated user no longer exists"));
        Long currentTimeStamp = LocalDateTime.now().toEpochSecond(ZoneOffset.UTC);
        if(currentTimeStamp >= validation.getValidFor()){
            return ServiceResponse.UNSUCCESSFUL;
        }
        validation.setVerifiedAt(currentTimeStamp);
        roommate.setAuthorized(true);
        accountValidationRepository.save(validation);
        roommateRepository.save(roommate);
        log.info("Successfully authenticated user and token. Saving to database....");
        messageBroker.produceSideEffectMessage(
                new SideEffect<>(roommate.getId(), roommate.getId(), String.class), kafkaTopics.successfulSignup());
        return ServiceResponse.SUCCESSFUL;
    }
}
