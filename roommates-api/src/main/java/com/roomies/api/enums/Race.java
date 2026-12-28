package com.roomies.api.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum Race {
    AFRICAN_OR_BLACK("Black/African American"),
    EUROPEAN_OR_WHITE("White/Caucasian"),
    ASIAN_OR_PACIFIC_ISLANDER("Asian/Pacific Islander"),
    MIDDLE_EASTERN("Middle Eastern/North African"),
    LATIN("Hispanic/Latino"),
    OTHER("Other");

    private final String value;
}
