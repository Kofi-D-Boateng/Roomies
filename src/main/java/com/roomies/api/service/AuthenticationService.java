package com.roomies.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.configuration.kafka.KafkaTopicsProperties;
import com.roomies.api.enums.MultiFactorVerificationType;
import com.roomies.api.enums.OAuthType;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.SideEffect;
import com.roomies.api.model.message.MfaChallengeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthenticationService {

    private static final Duration MFA_CHALLENGE_TTL = Duration.ofMinutes(10);
    private static final String MFA_USER_KEY_PREFIX = "mfa:user:";
    private static final String MFA_CODE_KEY_PREFIX = "mfa:code:";
    private static final RedisScript<String> CONSUME_MFA_CHALLENGE = new DefaultRedisScript<>(
            "local userId = redis.call('GET', KEYS[1]); "
                    + "local expectedCode = redis.call('GET', KEYS[2]); "
                    + "if userId and expectedCode and expectedCode == ARGV[1] then "
                    + "redis.call('DEL', KEYS[1], KEYS[2]); return userId; end; "
                    + "return '';",
            String.class);

    private final MessageBroker messageBroker;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final KafkaTopicsProperties kafkaTopics;

    public String createMfaChallenge(String userId, MultiFactorVerificationType method) {
        String challengeId = UUID.randomUUID().toString();
        String verificationCode = UUID.randomUUID().toString();
        String topic = topicFor(method);
        String message;
        try {
            message = objectMapper.writeValueAsString(
                    new MfaChallengeMessage(challengeId, userId, verificationCode));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize MFA challenge", exception);
        }

        String userKey = MFA_USER_KEY_PREFIX + challengeId;
        String codeKey = MFA_CODE_KEY_PREFIX + challengeId;
        redisTemplate.opsForValue().set(userKey, userId, MFA_CHALLENGE_TTL);
        redisTemplate.opsForValue().set(codeKey, verificationCode, MFA_CHALLENGE_TTL);

        try {
            messageBroker.produceSideEffectMessage(
                    new SideEffect<>(challengeId, message, MfaChallengeMessage.class), topic);
        } catch (IllegalStateException exception) {
            redisTemplate.delete(List.of(userKey, codeKey));
            throw exception;
        }
        return challengeId;
    }

    public Optional<String> consumeMfaChallenge(String challengeId, String verificationCode) {
        String userId = redisTemplate.execute(
                CONSUME_MFA_CHALLENGE,
                List.of(MFA_USER_KEY_PREFIX + challengeId, MFA_CODE_KEY_PREFIX + challengeId),
                verificationCode);
        return userId == null || userId.isBlank() ? Optional.empty() : Optional.of(userId);
    }
    public Optional<Roommate> authenticateUserWithOAuth(OAuthType oauthType, String userId) {
        switch (oauthType) {
            case GOOGLE -> {
                return googleOAuthRegistrationFlow(userId);
            }
            case FACEBOOK -> {
                return facebookOAuthRegistrationFlow(userId);
            }
            default -> {
                return Optional.empty();
            }
        }
    }

    private Optional<Roommate> googleOAuthRegistrationFlow(String userId) {
        return Optional.empty();
    }

    private Optional<Roommate> facebookOAuthRegistrationFlow(String userId) {
        return Optional.empty();
    }

    private String topicFor(MultiFactorVerificationType method) {
        return switch (method) {
            case EMAIL -> kafkaTopics.emailMultifactor();
            case SMS -> kafkaTopics.smsMultifactor();
        };
    }
}
