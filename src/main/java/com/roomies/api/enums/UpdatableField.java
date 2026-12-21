package com.roomies.api.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum UpdatableField {
    FIRST_NAME("First Name"),
    MIDDLE_NAME("Middle Name"),
    LAST_NAME("Last Name"),
    PHONE_NUMBER("Phone Number"),
    BIOGRAPHY("Biography"),
    OCCUPATION("Occupation"),
    ADDRESS("Address"),
    GENDER("Gender"),
    PREFERRED_GENDERS("Preferred Genders"),
    PREFERRED_RACES("Preferred Races"),
    MFA_CHOICE("MFA Choice"),
    PROFILE_PICTURE("Profile picture"),
    DATE_OF_BIRTH("Date Of Birth"),
    OAUTH("OAuth"),
    AVAILABILITY_DATE("Availability Date");

    private final String value;
}
