package com.roomies.api.model;

/**
 * @param messageId unique message id
 * @param payload serialized event payload
 * @param payloadType representation of payload
 */
public record SideEffect<T>(String messageId, String payload, Class<T> payloadType) {
}
