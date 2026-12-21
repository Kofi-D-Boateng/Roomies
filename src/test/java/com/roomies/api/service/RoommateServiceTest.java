package com.roomies.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.configuration.kafka.KafkaTopicsProperties;
import com.roomies.api.enums.Rating;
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
    private ObjectMapper objectMapper = new ObjectMapper();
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
}
