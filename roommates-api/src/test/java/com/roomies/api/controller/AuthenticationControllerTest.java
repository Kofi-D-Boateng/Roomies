package com.roomies.api.controller;

import com.roomies.api.enums.MultiFactorVerificationType;
import com.roomies.api.enums.OAuthType;
import com.roomies.api.model.Preference;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.request.LoginRequest;
import com.roomies.api.model.request.MfaVerificationRequest;
import com.roomies.api.model.response.LoginResult;
import com.roomies.api.service.AuthenticationService;
import com.roomies.api.service.RoommateService;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthenticationControllerTest {

    @Test
    void loginHandlesUnauthorizedTokenAndMfaFlows() {
        RoommateService roommates = mock(RoommateService.class);
        AuthenticationService authentication = mock(AuthenticationService.class);
        AuthenticationController controller = new AuthenticationController(roommates, authentication);
        LoginRequest request = new LoginRequest("person@example.com", "Password!1", 1234567890L);

        when(roommates.loginUser(request)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.UNAUTHORIZED, controller.loginRoommate(request).getStatusCode());

        Roommate user = Roommate.builder().id("user").build();
        when(roommates.loginUser(request)).thenReturn(Optional.of(
                new LoginResult(user, Optional.of(Pair.of("access", "refresh")))));
        assertEquals(HttpStatus.OK, controller.loginRoommate(request).getStatusCode());

        when(roommates.loginUser(request)).thenReturn(Optional.of(new LoginResult(user, Optional.empty())));
        assertSame(user, controller.loginRoommate(request).getBody());

        Preference preference = new Preference();
        preference.setMultiFactorVerificationType(MultiFactorVerificationType.EMAIL);
        user.setPreference(preference);
        when(authentication.createMfaChallenge("user", MultiFactorVerificationType.EMAIL)).thenReturn("challenge");
        assertEquals(HttpStatus.ACCEPTED, controller.loginRoommate(request).getStatusCode());

        MfaVerificationRequest mfaRequest = new MfaVerificationRequest("challenge", "123456");
        when(authentication.consumeMfaChallenge("challenge", "123456")).thenReturn(Optional.empty());
        assertEquals(HttpStatus.UNAUTHORIZED, controller.multiFactorAuthentication(mfaRequest).getStatusCode());

        when(authentication.consumeMfaChallenge("challenge", "123456")).thenReturn(Optional.of("user"));
        when(roommates.completeMfaLogin("user")).thenReturn(Optional.empty());
        assertEquals(HttpStatus.UNAUTHORIZED, controller.multiFactorAuthentication(mfaRequest).getStatusCode());
        when(roommates.completeMfaLogin("user")).thenReturn(Optional.of(Pair.of(user, Pair.of("a", "r"))));
        assertEquals(HttpStatus.OK, controller.multiFactorAuthentication(mfaRequest).getStatusCode());

        when(authentication.authenticateUserWithOAuth(OAuthType.GOOGLE, "provider-id"))
                .thenReturn(Optional.of(user));
        assertSame(user, controller.googleRegistration(OAuthType.GOOGLE, "provider-id").getBody());
        when(authentication.authenticateUserWithOAuth(OAuthType.GOOGLE, "missing")).thenReturn(Optional.empty());
        assertEquals(HttpStatus.UNAUTHORIZED,
                controller.googleRegistration(OAuthType.GOOGLE, "missing").getStatusCode());
    }
}
