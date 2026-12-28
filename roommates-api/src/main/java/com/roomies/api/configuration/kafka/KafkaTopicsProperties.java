package com.roomies.api.configuration.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "roomies.kafka.topics")
public record KafkaTopicsProperties(
        String emailVerification,
        String roomGeneration,
        String roomDestruction,
        String successfulSignup,
        String profileUpdates,
        String emailMultifactor,
        String smsMultifactor,
        String viewership,
        String search) {
}
