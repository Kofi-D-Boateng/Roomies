package com.roomies.api.controller;

import com.roomies.api.model.request.BlockRequest;
import com.roomies.api.model.request.RoommateMatchRequest;
import com.roomies.api.service.RoommateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@AllArgsConstructor
@RequestMapping(path = "/api/v1/roommate")
@Slf4j
@Tag(name = "Roommate Profiles", description = "Manage profiles and roommate requests")
@SecurityRequirement(name = "bearerAuth")
public class RoommateController {
    private final RoommateService roommateService;

    @GetMapping
    @Operation(summary = "Get a roommate profile", description = "Returns a profile by its user ID.")
    public ResponseEntity<?> getUserProfile(
            @Parameter(description = "User ID of the profile to retrieve", required = true)
            @RequestParam @NonNull String id) {
        return ResponseEntity.ok(roommateService.getProfile(id));
    }

    @PutMapping("/update")
    @Operation(summary = "Update a roommate profile", description = "Applies the supplied profile field updates.")
    public ResponseEntity<?> updateProfile(
            @Parameter(description = "User ID of the profile to update", required = true)
            @RequestParam String id,
            @org.springframework.web.bind.annotation.RequestBody
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Profile fields to update",
                    required = true,
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            schema = @Schema(
                                    type = "object",
                                    additionalProperties = Schema.AdditionalPropertiesValue.TRUE)))
            Map<String, Object> updateObjectMap) {
        log.info("Updating profile for user: {}", id);
        return ResponseEntity.ok(roommateService.updateProfile(id, updateObjectMap));
    }

    @PostMapping("/request")
    @Operation(summary = "Request a roommate match", description = "Creates a roommate request.")
    public ResponseEntity<?> requestRoommate(@RequestBody RoommateMatchRequest request) {
        roommateService.requestRoommate(request);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/request-response")
    @Operation(summary = "Respond to a roommate request", description = "Updates the status of a roommate request.")
    public ResponseEntity<?> acceptRequest(@RequestBody RoommateMatchRequest request) {
        roommateService.updateRequest(request);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/view")
    @Operation(summary = "Record a profile view", description = "Records that one user viewed another user's profile.")
    public ResponseEntity<?> increaseViewerShip(
            @Parameter(description = "ID of the user viewing the profile", required = true)
            @RequestParam("userId") String userId,
            @Parameter(description = "ID of the user whose profile was viewed", required = true)
            @RequestParam("viewedUserId") String viewedUserId) {
        roommateService.incrementViewership(userId, viewedUserId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/account-security")
    @Operation(summary = "Block a user", description = "Blocks a user for the specified account.")
    public ResponseEntity<?> blockRoommate(
            @Parameter(description = "ID of the user applying the block", required = true)
            @RequestParam("userId") String userId,
            @RequestBody BlockRequest blockRequest) {
        roommateService.blockRoommate(userId,blockRequest);
        return ResponseEntity.ok().build();
    }
}
