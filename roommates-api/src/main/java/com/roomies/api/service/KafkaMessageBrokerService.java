package com.roomies.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.model.SideEffect;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;

@Service
@RequiredArgsConstructor
public class KafkaMessageBrokerService implements MessageBroker {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public void produceSideEffectMessage(SideEffect<?> sideEffect, String topic) {
        String message;
        try {
            message = objectMapper.writeValueAsString(sideEffect);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize side effect", exception);
        }

        try {
            kafkaTemplate.send(topic, sideEffect.messageId(), message).get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while sending side effect", exception);
        } catch (ExecutionException exception) {
            throw new IllegalStateException("Could not send side effect", exception.getCause());
        }
    }
}
