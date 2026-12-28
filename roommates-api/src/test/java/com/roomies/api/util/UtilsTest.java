package com.roomies.api.util;

import jakarta.servlet.http.HttpServletRequest;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UtilsTest {

    @Test
    void validatesEmailsPasswordsAndObjectIds() {
        assertTrue(Utils.emailCheck("person@example.com"));
        assertFalse(Utils.emailCheck("not-an-email"));
        assertTrue(Utils.passwordChecker("Strong!Pass1"));
        assertFalse(Utils.passwordChecker("weak"));
        assertFalse(Utils.passwordChecker("  Strong!Pass1"));
        assertTrue(Utils.idChecker("507f1f77bcf86cd799439011"));
        assertFalse(Utils.idChecker(null));
        assertFalse(Utils.idChecker(" "));
        assertFalse(Utils.idChecker("not-an-id"));
    }

    @Test
    void convertsMongoIdsAndReadsTheRemoteAddress() {
        ObjectId objectId = new ObjectId("507f1f77bcf86cd799439011");
        assertEquals(objectId, Utils.toMongoId(objectId.toHexString()));
        assertEquals("not-an-id", Utils.toMongoId("not-an-id"));

        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn("192.0.2.1");
        assertEquals("192.0.2.1", Utils.getRealIp(request));
    }

    @Test
    void hashesValuesAndReturnsSearchProjection() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                Utils.sha256("abc"));
        Document projection = Utils.roommateSearchProjection();
        assertEquals(1, projection.get("firstName"));
        assertEquals(1, projection.get("location.country"));
        assertFalse(projection.containsKey("password"));
    }
}
