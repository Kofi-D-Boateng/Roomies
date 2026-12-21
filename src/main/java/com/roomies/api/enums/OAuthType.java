package com.roomies.api.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum OAuthType {
    FACEBOOK("Facebook"),
    GOOGLE("Google");

    private final String value;
}
