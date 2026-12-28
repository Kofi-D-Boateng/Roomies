package com.roomies.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.roomies.api.configuration.kafka.KafkaTopicsProperties;
import com.roomies.api.enums.Rating;
import com.roomies.api.enums.Gender;
import com.roomies.api.enums.MultiFactorVerificationType;
import com.roomies.api.enums.OAuthType;
import com.roomies.api.enums.Race;
import com.roomies.api.enums.RequestStatus;
import com.roomies.api.model.Demographic;
import com.roomies.api.model.GenericAddressInformation;
import com.roomies.api.model.Location;
import com.roomies.api.model.Preference;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.SideEffect;
import com.roomies.api.model.request.BlockRequest;
import com.roomies.api.model.request.LoginRequest;
import com.roomies.api.model.request.RoommateMatchRequest;
import com.roomies.api.repository.mongo.RoommateRepository;
import com.roomies.api.repository.redis.RoommateRedisRepository;
import com.roomies.api.service.location.AddressMappingService;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;
import java.util.Map;
import java.util.List;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoommateServiceTest {

    @Mock
    private RoommateRepository roommateRepository;
    @Mock
    private RoommateRedisRepository roommateRedisRepository;
    @Mock
    private ApiKeyManagementService apiKeyManagementService;
    @Mock
    private BCryptPasswordEncoder encoder;
    @Mock
    private AddressMappingService addressMappingService;
    @Mock
    private MessageBroker messageBroker;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    @Mock
    private KafkaTopicsProperties kafkaTopics;

    @InjectMocks
    private RoommateService roommateService;

    @Test
    void returnsCachedProfileWithoutReadingMongo() {
        Roommate profile = Roommate.builder().id("user-123").build();
        when(roommateRedisRepository.findById("user-123")).thenReturn(Optional.of(profile));

        assertSame(profile, roommateService.getProfile("user-123"));

        verify(roommateRepository, never()).findById("user-123");
    }

    @Test
    void loadsMongoProfileAndPopulatesCacheWhenCacheMisses() {
        Roommate profile = Roommate.builder().id("user-123").build();
        when(roommateRedisRepository.findById("user-123")).thenReturn(Optional.empty());
        when(roommateRepository.findById("user-123")).thenReturn(Optional.of(profile));

        assertSame(profile, roommateService.getProfile("user-123"));

        verify(roommateRedisRepository).save(profile);
    }

    @Test
    void authenticatesAuthorizedUsersAndIssuesTokensWhenMfaIsDisabled() {
        Roommate profile = Roommate.builder()
                .id("user-123")
                .email("user@example.com")
                .password("hashed-password")
                .authorized(true)
                .mfaActive(false)
                .build();
        when(roommateRepository.findByEmail(profile.getEmail())).thenReturn(Optional.of(profile));
        when(encoder.matches("correct-password", "hashed-password")).thenReturn(true);
        when(apiKeyManagementService.generateAccessAndRefreshToken("user-123"))
                .thenReturn(Pair.of("access-token", "refresh-token"));
        LoginRequest request = new LoginRequest(profile.getEmail(), "correct-password", 1234567890L);

        var result = roommateService.loginUser(request).orElseThrow();

        assertSame(profile, result.roommate());
        assertEquals(Pair.of("access-token", "refresh-token"), result.tokens().orElseThrow());
    }

    @Test
    void rejectsIncorrectPasswordWithoutIssuingTokens() {
        Roommate profile = Roommate.builder()
                .id("user-123")
                .email("user@example.com")
                .password("hashed-password")
                .authorized(true)
                .build();
        when(roommateRepository.findByEmail(profile.getEmail())).thenReturn(Optional.of(profile));
        when(encoder.matches("incorrect-password", "hashed-password")).thenReturn(false);

        assertTrue(roommateService.loginUser(
                new LoginRequest(profile.getEmail(), "incorrect-password", 1234567890L)).isEmpty());

        verify(apiKeyManagementService, never()).generateAccessAndRefreshToken(any());
    }

    @Test
    void appliesProfileFieldsUsingTheirEnumKeysAndPublishesTheUpdate() {
        when(kafkaTopics.profileUpdates()).thenReturn("profile-updates");
        Roommate profile = Roommate.builder().id("user-123").firstName("Before").build();
        when(roommateRedisRepository.findById("user-123")).thenReturn(Optional.of(profile));

        Roommate updated = roommateService.updateProfile("user-123", Map.of("FIRST_NAME", "After"));

        assertEquals("After", updated.getFirstName());
        verify(roommateRedisRepository).save(profile);
        ArgumentCaptor<SideEffect<?>> sideEffectCaptor = ArgumentCaptor.forClass(SideEffect.class);
        verify(messageBroker).produceSideEffectMessage(sideEffectCaptor.capture(), eq("profile-updates"));
        assertEquals("UpdateProfileMessage", sideEffectCaptor.getValue().payloadType().getSimpleName());
    }

    @Test
    void createsRoommateRequestMessageUsingResolvedProfilesAndTrimmedText() throws Exception {
        when(kafkaTopics.profileUpdates()).thenReturn("profile-updates");
        Roommate requester = Roommate.builder().id("requester").build();
        Roommate requested = Roommate.builder().id("requested").build();
        when(roommateRedisRepository.findById("requester")).thenReturn(Optional.of(requester));
        when(roommateRedisRepository.findById("requested")).thenReturn(Optional.of(requested));
        RoommateMatchRequest request = new RoommateMatchRequest(
                "requester", "requested", "  Hello there  ", com.roomies.api.enums.RequestStatus.PENDING);

        roommateService.requestRoommate(request);

        ArgumentCaptor<SideEffect<?>> sideEffectCaptor = ArgumentCaptor.forClass(SideEffect.class);
        verify(messageBroker).produceSideEffectMessage(sideEffectCaptor.capture(), eq("profile-updates"));
        SideEffect<?> sideEffect = sideEffectCaptor.getValue();
        assertEquals("CreateRoommateRequestMessage", sideEffect.payloadType().getSimpleName());
        var payload = objectMapper.readTree((String) sideEffect.payload());
        assertEquals("requested", payload.path("requestedId").asText());
        assertEquals("requester", payload.path("requstingId").asText());
        assertEquals("Hello there", payload.path("message").asText());
    }

    @Test
    void ratingAnAccountIsIdempotentForTheSameRater() {
        when(kafkaTopics.profileUpdates()).thenReturn("profile-updates");
        Roommate profile = Roommate.builder().id("profile").build();
        when(roommateRedisRepository.findById("profile")).thenReturn(Optional.of(profile));

        roommateService.adjustRating("profile", "rater", Rating.ONE);
        roommateService.adjustRating("profile", "rater", Rating.TWO);

        assertEquals(Rating.ONE, profile.getRatings().get("rater"));
        verify(roommateRedisRepository, org.mockito.Mockito.times(2)).save(profile);
    }

    @Test
    void blockingAnotherUserUpdatesBothCachedProfiles() {
        when(kafkaTopics.profileUpdates()).thenReturn("profile-updates");
        Roommate blocker = Roommate.builder().id("blocker").build();
        Roommate blocked = Roommate.builder().id("blocked").build();
        when(roommateRedisRepository.findById("blocker")).thenReturn(Optional.of(blocker));
        when(roommateRedisRepository.findById("blocked")).thenReturn(Optional.of(blocked));

        roommateService.blockRoommate("blocker", new BlockRequest("blocked", "Not a match"));

        assertEquals("blocked", blocker.getBlockedUsers().iterator().next().blockedId());
        assertEquals("blocker", blocked.getBlockedUsers().iterator().next().blockedId());
        verify(roommateRedisRepository).save(blocker);
        verify(roommateRedisRepository).save(blocked);
    }

    @Test
    void loadsProfilesFromMongoAndThrowsWhenNoProfileExists() {
        Roommate profile = Roommate.builder().id("mongo-user").build();
        when(roommateRedisRepository.findById("mongo-user")).thenReturn(Optional.empty());
        when(roommateRepository.findById("mongo-user")).thenReturn(Optional.of(profile));
        assertSame(profile, roommateService.getProfile("mongo-user"));

        when(roommateRedisRepository.findById("missing")).thenReturn(Optional.empty());
        when(roommateRepository.findById("missing")).thenReturn(Optional.empty());
        org.junit.jupiter.api.Assertions.assertThrows(
                java.util.NoSuchElementException.class, () -> roommateService.getProfile("missing"));
    }

    @Test
    void resolvesMultipleProfilesWithoutDuplicates() {
        Roommate first = Roommate.builder().id("first").build();
        Roommate second = Roommate.builder().id("second").build();
        when(roommateRedisRepository.findById("first")).thenReturn(Optional.of(first));
        when(roommateRedisRepository.findById("second")).thenReturn(Optional.of(second));

        assertEquals(java.util.Set.of(first, second), roommateService.getAvailableRoommates("first,second,first"));
    }

    @Test
    void completesMfaLoginOnlyForAuthorizedMfaProfiles() {
        Roommate profile = Roommate.builder().id("user").authorized(true).mfaActive(true).build();
        when(roommateRepository.findById("user")).thenReturn(Optional.of(profile));
        when(apiKeyManagementService.generateAccessAndRefreshToken("user"))
                .thenReturn(Pair.of("access", "refresh"));

        assertEquals(Pair.of(profile, Pair.of("access", "refresh")),
                roommateService.completeMfaLogin("user").orElseThrow());
        verify(roommateRepository).findById("user");
    }

    @Test
    void rejectsUnauthorizedOrPasswordlessLogin() {
        Roommate unauthorized = Roommate.builder().email("unauthorized@example.com").authorized(false).build();
        Roommate passwordless = Roommate.builder().email("passwordless@example.com")
                .authorized(true).password(null).build();
        when(roommateRepository.findByEmail(unauthorized.getEmail())).thenReturn(Optional.of(unauthorized));
        when(roommateRepository.findByEmail(passwordless.getEmail())).thenReturn(Optional.of(passwordless));

        assertTrue(roommateService.loginUser(new LoginRequest(unauthorized.getEmail(), "pw", 1L)).isEmpty());
        assertTrue(roommateService.loginUser(new LoginRequest(passwordless.getEmail(), "pw", 1L)).isEmpty());
        verify(apiKeyManagementService, never()).generateAccessAndRefreshToken(any());
    }

    @Test
    void doesNotIssueTokensDuringMfaLogin() {
        Roommate profile = Roommate.builder()
                .id("mfa-user")
                .email("mfa@example.com")
                .password("hashed")
                .authorized(true)
                .mfaActive(true)
                .build();
        when(roommateRepository.findByEmail(profile.getEmail())).thenReturn(Optional.of(profile));
        when(encoder.matches("password", "hashed")).thenReturn(true);

        assertTrue(roommateService.loginUser(
                new LoginRequest(profile.getEmail(), "password", 1L)).orElseThrow().tokens().isEmpty());
        verify(apiKeyManagementService, never()).generateAccessAndRefreshToken(any());
    }

    @Test
    void appliesAllSupportedProfileUpdatesAndPublishesTheResult() {
        when(kafkaTopics.profileUpdates()).thenReturn("profile-updates");
        Preference preference = new Preference();
        Demographic demographics = Demographic.builder().build();
        Roommate profile = Roommate.builder().id("user").preference(preference).demographics(demographics).build();
        when(roommateRedisRepository.findById("user")).thenReturn(Optional.of(profile));
        LocalDate date = LocalDate.of(1990, 1, 2);
        Map<String, Object> updates = Map.ofEntries(
                Map.entry("FIRST_NAME", "Ada"),
                Map.entry("MIDDLE_NAME", "M"),
                Map.entry("LAST_NAME", "Lovelace"),
                Map.entry("PHONE_NUMBER", 1234567890L),
                Map.entry("BIOGRAPHY", "Bio"),
                Map.entry("OCCUPATION", "Engineer"),
                Map.entry("GENDER", Gender.FEMALE.name()),
                Map.entry("MFA_CHOICE", MultiFactorVerificationType.EMAIL.name()),
                Map.entry("PROFILE_PICTURE", "picture"),
                Map.entry("DATE_OF_BIRTH", date),
                Map.entry("OAUTH", OAuthType.GOOGLE.name()),
                Map.entry("PREFERRED_RACES", Race.ASIAN_OR_PACIFIC_ISLANDER.name()),
                Map.entry("PREFERRED_GENDERS", Gender.FEMALE.name()),
                Map.entry("AVAILABILITY_DATE", date));

        roommateService.updateProfile("user", updates);

        assertEquals("Ada", profile.getFirstName());
        assertEquals("M", profile.getMiddleName());
        assertEquals("Lovelace", profile.getLastName());
        assertEquals(1234567890L, profile.getPhoneNumber());
        assertEquals("Bio", profile.getBiography());
        assertEquals("Engineer", demographics.getOccupation());
        assertEquals(Gender.FEMALE, demographics.getGender());
        assertEquals(MultiFactorVerificationType.EMAIL, preference.getMultiFactorVerificationType());
        assertEquals("picture", profile.getProfilePicture());
        assertEquals(date, profile.getDateOfBirth());
        assertEquals(OAuthType.GOOGLE, preference.getOAuthType());
        assertEquals(java.util.Set.of(Race.ASIAN_OR_PACIFIC_ISLANDER), preference.getRaces());
        assertEquals(java.util.Set.of(Gender.FEMALE), preference.getGenders());
        assertEquals(date, profile.getAvailabilityDate());
    }

    @Test
    void mapsAddressAndHandlesRequestUpdatesAndViewership() {
        when(kafkaTopics.profileUpdates()).thenReturn("profile-updates");
        Roommate profile = Roommate.builder().id("user").build();
        when(roommateRedisRepository.findById("user")).thenReturn(Optional.of(profile));
        GenericAddressInformation address = new GenericAddressInformation(
                "formatted", List.of("line"), "building", "12", "Street", "unit", "sub",
                "county", "city", "state", "zip", "country", "US", null);
        when(addressMappingService.mapAddress("address")).thenReturn(address);

        Roommate updated = roommateService.updateProfile("user", Map.of("ADDRESS", "address"));
        assertEquals("formatted", updated.getLocation().getFormattedAddress());
        assertEquals("US", updated.getLocation().getCountryCode());

        roommateService.updateRequest(new RoommateMatchRequest("user", "other", null, RequestStatus.ACCEPTED));
        roommateService.incrementViewership("user", "viewer");
        assertTrue(profile.getViewersSet().contains("viewer"));
        verify(messageBroker, org.mockito.Mockito.times(3))
                .produceSideEffectMessage(any(), eq("profile-updates"));
    }

    @Test
    void wrapsProfileMessageSerializationFailures() throws Exception {
        Roommate profile = Roommate.builder().id("user").build();
        when(roommateRedisRepository.findById("user")).thenReturn(Optional.of(profile));
        org.mockito.Mockito.doThrow(new JsonProcessingException("invalid profile") {})
                .when(objectMapper).writeValueAsString(any());

        IllegalStateException failure = org.junit.jupiter.api.Assertions.assertThrows(
                IllegalStateException.class,
                () -> roommateService.updateProfile("user", Map.of("FIRST_NAME", "Ada")));

        assertEquals("Could not serialize profile side effect", failure.getMessage());
    }
}
