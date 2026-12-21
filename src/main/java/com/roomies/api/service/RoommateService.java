package com.roomies.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.configuration.kafka.KafkaTopicsProperties;
import com.roomies.api.enums.*;
import com.roomies.api.model.GenericAddressInformation;
import com.roomies.api.model.Location;
import com.roomies.api.model.SideEffect;
import com.roomies.api.model.message.CreateRoommateRequestMessage;
import com.roomies.api.model.message.UpdateProfileMessage;
import com.roomies.api.model.message.UpdateRoommateRequestMessage;
import com.roomies.api.model.request.BlockRequest;
import com.roomies.api.model.request.LoginRequest;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.request.RoommateMatchRequest;
import com.roomies.api.model.response.LoginResult;
import com.roomies.api.repository.mongo.*;
import com.roomies.api.repository.redis.RoommateRedisRepository;
import com.roomies.api.service.location.AddressMappingService;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Service which performs CRUD operation to user profiles. The service should be constrained
 * to getting, updating, and creation of all matching agreements between users.
 *
 * @author Kofi Boateng
 */

/*
Thoughts: Methods which augment the state of a profile should have two responsibilities
1. Update the cached view of the profile to serve quickly
2. Push any event based actions to a kafka topic where a secondary application can
apply the state changes over the database.
*/

@Service
@RequiredArgsConstructor
public class RoommateService {
    private static final String DEFAULT_MESSAGE = "Symbiotic Link";

    private final RoommateRepository roommateRepository;

    private final RoommateRedisRepository roommateRedisRepository;

    private final ApiKeyManagementService apiKeyManagementService;

    private final BCryptPasswordEncoder encoder;

    private final ObjectMapper objectMapper;

    private final AddressMappingService addressMappingService;

    private final MessageBroker messageBroker;

    private final KafkaTopicsProperties kafkaTopics;

    public Roommate getProfile(@NonNull String id) {
        return roommateRedisRepository.findById(id)
                .map(roommate -> (Roommate) roommate)
                .or(() -> {
                    var roommate = roommateRepository.findById(id);
                    roommate.ifPresent(value -> roommateRedisRepository.save(value));
                    return roommate;
                }).orElseThrow();
    }

    public Collection<Roommate> getAvailableRoommates(String ids) {
        return Arrays.stream(ids.split(","))
                .map(this::getProfile)
                .collect(Collectors.toSet());
    }

    public Optional<LoginResult> loginUser(@NonNull LoginRequest request) {
        return roommateRepository.findByEmail(request.email())
                .filter(Roommate::isAuthorized)
                .filter(profile -> profile.getPassword() != null
                        && encoder.matches(request.password(), profile.getPassword()))
                .map(profile -> {
                    Optional<Pair<String, String>> tokens = profile.isMfaActive()
                            ? Optional.empty()
                            : Optional.of(apiKeyManagementService.generateAccessAndRefreshToken(profile.getId()));
                    return new LoginResult(profile, tokens);
                });
    }

    public Optional<Pair<Roommate, Pair<String, String>>> completeMfaLogin(@NonNull String userId) {
        return roommateRepository.findById(userId)
                .filter(Roommate::isAuthorized)
                .filter(Roommate::isMfaActive)
                .map(profile -> Pair.of(profile,
                        apiKeyManagementService.generateAccessAndRefreshToken(profile.getId())));
    }

    public Roommate updateProfile(@NonNull String userId, Map<String, Object> updatedFields) {
        var user = getProfile(userId);
        updatedFields.keySet().stream()
                .map(UpdatableField::valueOf)
                .forEach(field -> {
                    switch (field) {
                    case FIRST_NAME -> user.setFirstName((String) updatedFields.get(field.name()));
                    case MIDDLE_NAME -> user.setMiddleName((String) updatedFields.get(field.name()));
                    case LAST_NAME -> user.setLastName((String) updatedFields.get(field.name()));
                    case PHONE_NUMBER -> user.setPhoneNumber((Long) updatedFields.get(field.name()));
                    case BIOGRAPHY -> user.setBiography((String) updatedFields.get(field.name()));
                    case OCCUPATION -> user.getDemographics().setOccupation((String) updatedFields.get(field.name()));
                    case ADDRESS -> setAddressParts(user, (String) updatedFields.get(field.name()));
                    case GENDER -> user.getDemographics().setGender(Gender.valueOf((String) updatedFields.get(field.name())));
                    case MFA_CHOICE -> user.getPreference()
                            .setMultiFactorVerificationType(MultiFactorVerificationType.valueOf((String) updatedFields.get(field.name())));
                    case PROFILE_PICTURE -> user.setProfilePicture((String) updatedFields.get(field.name()));
                    case DATE_OF_BIRTH -> user.setDateOfBirth((LocalDate) updatedFields.get(field.name()));
                    case OAUTH -> user.getPreference()
                            .setOAuthType(OAuthType.valueOf((String) updatedFields.get(field.name())));
                    case PREFERRED_RACES -> user.getPreference()
                            .setRaces(setCollection((String) (updatedFields.get(field.name())), Race::valueOf));
                    case PREFERRED_GENDERS -> user.getPreference()
                            .setGenders(setCollection((String) (updatedFields.get(field.name())),Gender::valueOf));
                    case AVAILABILITY_DATE -> user.setAvailabilityDate((LocalDate) updatedFields.get(field.name()));
                    }
                });

        cacheValue(userId, user);
        produceSideEffect(new UpdateProfileMessage(user));
        return user;
    }

    public void requestRoommate(RoommateMatchRequest request) {
        var user = getProfile(request.userId());
        var requestedRoommate = getProfile(request.requestedRoommateId());

        produceSideEffect(new CreateRoommateRequestMessage(requestedRoommate.getId(), user.getId(), request.message().trim()));
    }

    public void updateRequest(@NonNull RoommateMatchRequest request) {
        produceSideEffect(new UpdateRoommateRequestMessage(request.requestedRoommateId(), request.status()));
    }

    public void adjustRating(@NonNull String userId, @NonNull String raterId, @NonNull Rating rating) {
        var user = getProfile(userId);
        user.getRatings().putIfAbsent(raterId, rating);
        cacheValue(userId, user);
        produceSideEffect(new UpdateProfileMessage(user));
    }

    public void blockRoommate(@NonNull String userId, BlockRequest request) {
        /*
            To reduce look ups to DB, we will only update
            the user who requested the blocking in the db.
            We will add a link to the blocked user side so
            that when we pull accounts we can do it from
            the cache and hide accounts on both sides.
            On restart, the correct blockage link will be
            reflected in the DB.
         */
        var user = getProfile(userId);
        var blockedUser = getProfile(request.blockedId());
        user.getBlockedUsers().add(request);
        blockedUser.getBlockedUsers().add(new BlockRequest(userId, DEFAULT_MESSAGE));
        cacheValue(request.blockedId(), blockedUser);
        cacheValue(userId, user);
        produceSideEffect(new UpdateProfileMessage(user));
    }

    public void incrementViewership(@NonNull String userId, @NonNull String viewedUserId) {
        var user = getProfile(userId);
        user.getViewersSet().add(viewedUserId);
        cacheValue(userId, user);
        produceSideEffect(new UpdateProfileMessage(user));
    }

    private void cacheValue(@NonNull String key, @NonNull Roommate value) {
        roommateRedisRepository.save(value);
    }

    private void produceSideEffect(Object payload) {
        String serializedPayload;
        try {
            serializedPayload = objectMapper.writeValueAsString(payload);
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize profile side effect", exception);
        }
        SideEffect<?> sideEffect = new SideEffect<>(
                UUID.randomUUID().toString(), serializedPayload, payload.getClass());
        messageBroker.produceSideEffectMessage(sideEffect, kafkaTopics.profileUpdates());
    }

    private void setAddressParts(Roommate user, String address) {
        GenericAddressInformation addressInformation = addressMappingService.mapAddress(address);
        user.setLocation(Location.builder()
                .formattedAddress(addressInformation.formattedAddress())
                .addressLines(addressInformation.addressLines())
                .buildingName(addressInformation.buildingName())
                .streetNumber(addressInformation.streetNumber())
                .street(addressInformation.street())
                .unit(addressInformation.unit())
                .subLocality(addressInformation.subLocality())
                .subAdministrativeArea(addressInformation.subAdministrativeArea())
                .locality(addressInformation.locality())
                .administrativeArea(addressInformation.administrativeArea())
                .postalCode(addressInformation.postalCode())
                .country(addressInformation.country())
                .countryCode(addressInformation.countryCode())
                .geoPoint(addressInformation.geoPoint())
                .build());
    }

    private <T> Set<T> setCollection(String value, Function<String, T> mapper) {
        return Arrays.stream(value.split(",")).map(mapper).collect(Collectors.toSet());
    }
}
