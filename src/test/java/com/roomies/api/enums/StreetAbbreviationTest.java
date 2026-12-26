package com.roomies.api.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StreetAbbreviationTest {

    @Test
    void abbreviatesKnownStreetSuffixAndKeepsUnknownValues() {
        assertEquals("Ave", StreetAbbreviation.abbreviate("Avenue"));
        assertEquals("Unlisted", StreetAbbreviation.abbreviate("Unlisted"));
    }
}
