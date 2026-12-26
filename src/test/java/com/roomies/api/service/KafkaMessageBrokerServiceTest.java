package com.roomies.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.roomies.api.model.SideEffect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaMessageBrokerServiceTest {
    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private KafkaMessageBrokerService messageBroker;

    @Test
    void serializesAndWaitsForSideEffectToBePublished() throws Exception {
        SideEffect<String> sideEffect = new SideEffect<>("message-123", "payload", String.class);
        String serializedSideEffect = "{\"messageId\":\"message-123\",\"payload\":\"payload\","
                + "\"payloadType\":\"java.lang.String\"}";
        CompletableFuture<SendResult<String, String>> sent = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send("profile-updates", "message-123", serializedSideEffect))
                .thenReturn(sent);

        messageBroker.produceSideEffectMessage(sideEffect, "profile-updates");

        verify(kafkaTemplate).send("profile-updates", "message-123", serializedSideEffect);
    }

    @Test
    void surfacesKafkaFailure() throws Exception {
        SideEffect<String> sideEffect = new SideEffect<>("message-123", "payload", String.class);
        RuntimeException failure = new RuntimeException("broker unavailable");
        String serializedSideEffect = "{\"messageId\":\"message-123\",\"payload\":\"payload\","
                + "\"payloadType\":\"java.lang.String\"}";
        when(kafkaTemplate.send("profile-updates", "message-123", serializedSideEffect))
                .thenReturn(CompletableFuture.failedFuture(failure));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> messageBroker.produceSideEffectMessage(sideEffect, "profile-updates"));

        assertEquals(failure, exception.getCause());
    }

    @Test
    void restoresInterruptStatusWhenKafkaSendIsInterrupted() throws Exception {
        SideEffect<String> sideEffect = new SideEffect<>("message-123", "payload", String.class);
        String serializedSideEffect = "{\"messageId\":\"message-123\",\"payload\":\"payload\","
                + "\"payloadType\":\"java.lang.String\"}";
        when(kafkaTemplate.send("profile-updates", "message-123", serializedSideEffect))
                .thenReturn(new CompletableFuture<>());
        Thread.currentThread().interrupt();

        try {
            IllegalStateException exception = assertThrows(IllegalStateException.class,
                    () -> messageBroker.produceSideEffectMessage(sideEffect, "profile-updates"));
            assertEquals("Interrupted while sending side effect", exception.getMessage());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void wrapsSerializationFailure() throws Exception {
        ObjectMapper failingMapper = org.mockito.Mockito.mock(ObjectMapper.class);
        when(failingMapper.writeValueAsString(any(SideEffect.class)))
                .thenThrow(new JsonProcessingException("invalid payload") {});
        KafkaMessageBrokerService service = new KafkaMessageBrokerService(kafkaTemplate, failingMapper);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.produceSideEffectMessage(
                        new SideEffect<>("id", "payload", String.class), "topic"));

        assertEquals("Could not serialize side effect", exception.getMessage());
    }
}
