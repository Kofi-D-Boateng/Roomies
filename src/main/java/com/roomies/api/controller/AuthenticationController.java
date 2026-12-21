package com.roomies.api.controller;

import com.roomies.api.enums.OAuthType;
import com.roomies.api.model.request.MfaVerificationRequest;
import com.roomies.api.model.request.LoginRequest;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.response.LoginResult;
import com.roomies.api.model.response.MfaChallengeResponse;
import com.roomies.api.service.AuthenticationService;
import com.roomies.api.service.RoommateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping(path = "/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication", description = "Sign in and verify user identity")
public class AuthenticationController {

    private final RoommateService roommateService;

    private final AuthenticationService authenticationService;

    @PostMapping("/login")
    @Operation(summary = "Log in", description = "Authenticates a user and returns an access token or an MFA challenge.")
    public ResponseEntity<?> loginRoommate(@RequestBody LoginRequest request) {
        log.info("Attempting user login @ {}", LocalDateTime.now());
        var result = roommateService.loginUser(request);
        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        LoginResult loginResult = result.get();
        Roommate roommate = loginResult.roommate();
        if (loginResult.tokens().isPresent()) {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Pair.of(roommate, loginResult.tokens().get()));
        }

        if (roommate.getPreference() == null
                || roommate.getPreference().getMultiFactorVerificationType() == null) {
            return ResponseEntity.ok(roommate);
        }

        String challengeId = authenticationService.createMfaChallenge(
                roommate.getId(), roommate.getPreference().getMultiFactorVerificationType());
        return ResponseEntity.accepted().body(new MfaChallengeResponse(challengeId));
    }

    @GetMapping("/oauth")
    @Operation(summary = "Authenticate with OAuth", description = "Authenticates a user using an OAuth provider and provider user ID.")
    public ResponseEntity<?> googleRegistration(
            @Parameter(description = "OAuth provider type", required = true)
            @RequestParam OAuthType oauthType,
            @Parameter(description = "User ID provided by the OAuth provider", required = true)
            @RequestParam String id) {
        return authenticationService.authenticateUserWithOAuth(oauthType, id)
        .map(user -> ResponseEntity.ok(user))
        .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    @PostMapping("/multiFactor")
    @Operation(summary = "Complete multi-factor authentication", description = "Verifies an MFA challenge and completes the login.")
    public ResponseEntity<?> multiFactorAuthentication(@RequestBody MfaVerificationRequest request) {
        var userId = authenticationService.consumeMfaChallenge(
                request.challengeId(), request.verificationCode());
        if (userId.isEmpty()) {
            log.warn("Failed to verify multi-factor challenge");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return roommateService.completeMfaLogin(userId.get())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }
}
