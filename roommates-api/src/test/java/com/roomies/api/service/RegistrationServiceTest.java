package com.roomies.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.roomies.api.configuration.kafka.KafkaTopicsProperties;
import com.roomies.api.enums.ServiceResponse;
import com.roomies.api.model.AccountValidation;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.SideEffect;
import com.roomies.api.model.request.RegistrationRequest;
import com.roomies.api.repository.mongo.AccountValidationRepository;
import com.roomies.api.repository.mongo.RoommateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {
    @Mock
    private RoommateRepository roommateRepository;
    @Mock
    private AccountValidationRepository accountValidationRepository;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private MessageBroker messageBroker;
    @Mock
    private BCryptPasswordEncoder encoder;

    @Mock
    private KafkaTopicsProperties kafkaTopics;

    @InjectMocks
    private RegistrationService registrationService;

    @Test
    void wrapsEmailVerificationPayloadBeforePublishing() throws Exception {
        when(kafkaTopics.emailVerification()).thenReturn("email-verification");
        RegistrationRequest request = new RegistrationRequest(
                "user@example.com", "password", LocalDate.of(1990, 1, 1), "government-id", 1234567890L);
        when(encoder.encode("government-id")).thenReturn("hashed-id");
        when(encoder.encode("password")).thenReturn("hashed-password");
        when(roommateRepository.findByEmail(request.email())).thenReturn(Optional.empty());
        when(roommateRepository.save(any(Roommate.class))).thenAnswer(invocation -> {
            Roommate roommate = invocation.getArgument(0);
            roommate.setId("user-123");
            return roommate;
        });
        when(objectMapper.writeValueAsString(any(RegistrationService.Message.class))).thenReturn("verification-payload");

        assertEquals(ServiceResponse.SUCCESSFUL, registrationService.registerNewUser(request));

        ArgumentCaptor<Roommate> roommateCaptor = ArgumentCaptor.forClass(Roommate.class);
        verify(roommateRepository).save(roommateCaptor.capture());
        assertNotNull(roommateCaptor.getValue().getDemographics());
        assertNotNull(roommateCaptor.getValue().getLocation());

        ArgumentCaptor<SideEffect<?>> sideEffectCaptor = ArgumentCaptor.forClass(SideEffect.class);
        verify(messageBroker).produceSideEffectMessage(sideEffectCaptor.capture(), org.mockito.ArgumentMatchers.eq("email-verification"));
        assertEquals("verification-payload", sideEffectCaptor.getValue().payload());
        assertEquals(RegistrationService.Message.class, sideEffectCaptor.getValue().payloadType());
    }

    @Test
    void rejectsRegistrationWhenTheEmailAlreadyExists() {
        RegistrationRequest request = new RegistrationRequest(
                "user@example.com", "password", LocalDate.of(1990, 1, 1), "government-id", 1234567890L);
        when(roommateRepository.findByEmail(request.email()))
                .thenReturn(Optional.of(Roommate.builder().email(request.email()).build()));

        assertEquals(ServiceResponse.FAULTY_IDENTIFIERS, registrationService.registerNewUser(request));

        verify(roommateRepository, never()).save(any(Roommate.class));
        verify(accountValidationRepository, never()).save(any(AccountValidation.class));
        verify(messageBroker, never()).produceSideEffectMessage(any(), any());
    }

    @Test
    void wrapsSuccessfulSignupPayloadBeforePublishing() {
        when(kafkaTopics.successfulSignup()).thenReturn("successful-signup");
        AccountValidation validation = new AccountValidation();
        validation.setUserId("user-123");
        validation.setVerificationToken("verification-token");
        validation.setValidFor(LocalDateTime.now().plusMinutes(10).toEpochSecond(ZoneOffset.UTC));
        Roommate roommate = Roommate.builder().id("user-123").build();
        when(accountValidationRepository.findVerificationToken("verification-token"))
                .thenReturn(Optional.of(validation));
        when(roommateRepository.findById("user-123")).thenReturn(Optional.of(roommate));

        assertEquals(ServiceResponse.SUCCESSFUL, registrationService.verification("verification-token"));

        ArgumentCaptor<SideEffect<?>> sideEffectCaptor = ArgumentCaptor.forClass(SideEffect.class);
        verify(messageBroker).produceSideEffectMessage(sideEffectCaptor.capture(),
                org.mockito.ArgumentMatchers.eq("successful-signup"));
        assertEquals("user-123", sideEffectCaptor.getValue().messageId());
        assertEquals("user-123", sideEffectCaptor.getValue().payload());
        assertEquals(String.class, sideEffectCaptor.getValue().payloadType());
    }

    @Test
    void doesNotAuthorizeOrPublishAnExpiredVerificationToken() {
        AccountValidation validation = new AccountValidation();
        validation.setUserId("user-123");
        validation.setVerificationToken("expired-token");
        validation.setValidFor(LocalDateTime.now().minusMinutes(1).toEpochSecond(ZoneOffset.UTC));
        Roommate roommate = Roommate.builder().id("user-123").authorized(false).build();
        when(accountValidationRepository.findVerificationToken("expired-token"))
                .thenReturn(Optional.of(validation));
        when(roommateRepository.findById("user-123")).thenReturn(Optional.of(roommate));

        assertEquals(ServiceResponse.UNSUCCESSFUL, registrationService.verification("expired-token"));

        assertFalse(roommate.isAuthorized());
        verify(accountValidationRepository, never()).save(validation);
        verify(roommateRepository, never()).save(roommate);
        verify(messageBroker, never()).produceSideEffectMessage(any(), any());
    }

    @Test
    void rejectsUnknownVerificationTokens() {
        when(accountValidationRepository.findVerificationToken("unknown")).thenReturn(Optional.empty());

        assertEquals(ServiceResponse.FAULTY_TOKEN, registrationService.verification("unknown"));
    }

    @Test
    void wrapsRegistrationMessageSerializationFailure() throws Exception {
        RegistrationRequest request = new RegistrationRequest(
                "user@example.com", "password", LocalDate.of(1990, 1, 1), "government-id", 1234567890L);
        when(encoder.encode("government-id")).thenReturn("hashed-id");
        when(encoder.encode("password")).thenReturn("hashed-password");
        when(roommateRepository.findByEmail(request.email())).thenReturn(Optional.empty());
        when(roommateRepository.save(any(Roommate.class))).thenAnswer(invocation -> {
            Roommate roommate = invocation.getArgument(0);
            roommate.setId("user-123");
            return roommate;
        });
        when(objectMapper.writeValueAsString(any(RegistrationService.Message.class)))
                .thenThrow(new JsonProcessingException("bad message") {});

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> registrationService.registerNewUser(request));

        assertEquals("Could not serialize email verification message", failure.getMessage());
    }

    @Test
    void reportsWhenAValidatedUserNoLongerExists() {
        AccountValidation validation = new AccountValidation();
        validation.setUserId("deleted-user");
        validation.setValidFor(LocalDateTime.now().plusMinutes(1).toEpochSecond(ZoneOffset.UTC));
        when(accountValidationRepository.findVerificationToken("token")).thenReturn(Optional.of(validation));
        when(roommateRepository.findById("deleted-user")).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> registrationService.verification("token"));
    }
}
