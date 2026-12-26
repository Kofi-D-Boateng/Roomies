package com.roomies.api.service;

import com.roomies.api.model.SideEffect;

public interface MessageBroker {
    void produceSideEffectMessage(SideEffect<?> sideEffect, String topic);
}
