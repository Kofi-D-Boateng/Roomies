package com.roomies.api.enums;

import java.util.Arrays;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum StreetAbbreviation {
    AVENUE("Avenue", "Ave"),
    BOULEVARD("Boulevard", "Blvd"),
    CIRCLE("Circle", "Cir"),
    COURT("Court", "Ct"),
    DRIVE("Drive", "Dr"),
    LANE("Lane", "Ln"),
    ROAD("Road", "Rd"),
    STREET("Street", "St"),
    TERRACE("Terrace", "Ter"),
    WAY("Way", "Way"),
    PARKWAY("Parkway", "Pkwy"),
    PLACE("Place", "Pl"),
    SQUARE("Square", "Sq"),
    ALLEY("Alley", "Aly"),
    LOOP("Loop", "Loop"),
    CRESCENT("Crescent", "Cres"),
    COVE("Cove", "Cove"),
    HEIGHTS("Heights", "Hts"),
    EXPRESSWAY("Expressway", "Expy"),
    MEWS("Mews", "Mews"),
    PROMENADE("Promenade", "Prom"),
    CROSSING("Crossing", "Xing"),
    TRAIL("Trail", "Trl"),
    GREEN("Green", "Green"),
    PLAZA("Plaza", "Plz"),
    RIDGE("Ridge", "Rdg"),
    LANDING("Landing", "Lndg"),
    POINT("Point", "Pt"),
    PASS("Pass", "Pass"),
    WALK("Walk", "Walk");

    private final String fullName;
    private final String abbreviation;

    public static String abbreviate(String streetSuffix) {
        return Arrays.stream(values())
                .filter(suffix -> suffix.fullName.equals(streetSuffix))
                .map(suffix -> suffix.abbreviation)
                .findFirst()
                .orElse(streetSuffix);
    }
}
