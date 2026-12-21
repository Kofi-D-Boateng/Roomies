package com.roomies.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.configuration.kafka.KafkaTopicsProperties;
import com.roomies.api.enums.MultiFactorVerificationType;
import com.roomies.api.model.SideEffect;
import com.roomies.api.model.message.MfaChallengeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private MessageBroker messageBroker;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private KafkaTopicsProperties kafkaTopics;

    @InjectMocks
    private AuthenticationService authenticationService;

    @Test
    void storesAndSendsAnMfaChallengeWithoutReturningTheCode() throws Exception {
        when(kafkaTopics.emailMultifactor()).thenReturn("email-multiFactor");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(objectMapper.writeValueAsString(any(MfaChallengeMessage.class))).thenReturn("serialized-message");
        String challengeId = authenticationService.createMfaChallenge(
                "user-123", MultiFactorVerificationType.EMAIL);

        ArgumentCaptor<MfaChallengeMessage> challengeCaptor = ArgumentCaptor.forClass(MfaChallengeMessage.class);
        verify(objectMapper).writeValueAsString(challengeCaptor.capture());
        MfaChallengeMessage challenge = challengeCaptor.getValue();
        assertEquals(challengeId, challenge.challengeId());
        assertEquals("user-123", challenge.userId());
        assertFalse(challengeId.equals(challenge.verificationCode()));

        ArgumentCaptor<SideEffect<?>> sideEffectCaptor = ArgumentCaptor.forClass(SideEffect.class);
        verify(messageBroker).produceSideEffectMessage(sideEffectCaptor.capture(), eq("email-multiFactor"));
        assertEquals(challengeId, sideEffectCaptor.getValue().messageId());
        assertEquals("serialized-message", sideEffectCaptor.getValue().payload());
        assertEquals(MfaChallengeMessage.class, sideEffectCaptor.getValue().payloadType());
        verify(valueOperations).set("mfa:user:" + challengeId, "user-123", Duration.ofMinutes(10));
        verify(valueOperations).set("mfa:code:" + challengeId,
                challenge.verificationCode(), Duration.ofMinutes(10));
    }

    @Test
    @SuppressWarnings("unchecked")
    void consumesAValidMfaChallengeAndReturnsItsUser() {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), eq("valid-code")))
                .thenReturn("user-123");

        assertEquals(Optional.of("user-123"),
                authenticationService.consumeMfaChallenge("challenge-id", "valid-code"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void rejectsAnInvalidMfaChallenge() {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), eq("wrong-code")))
                .thenReturn("");

        assertEquals(Optional.empty(),
                authenticationService.consumeMfaChallenge("challenge-id", "wrong-code"));
    }
}
