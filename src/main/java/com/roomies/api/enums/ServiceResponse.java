package com.roomies.api.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum ServiceResponse {
    FAULTY_IDENTIFIERS("Faulty Identifiers"),
    FAULTY_EMAIL_OR_PASSWORD("Faulty Email or Password"),
    FAULTY_TOKEN("Faulty Token"),
    GENDER_MISMATCH("Gender Mismatch"),
    SUCCESSFUL("Successful"),
    USED_EMAIL("Used Email"),
    UNSUCCESSFUL("Unsuccessful");

    private final String value;
}
