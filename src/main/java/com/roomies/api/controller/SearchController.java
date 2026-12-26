package com.roomies.api.controller;

import com.roomies.api.model.request.SearchRequest;
import com.roomies.api.service.SearchService;
import com.roomies.api.util.Utils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/api/v1/search")
@Slf4j
@Tag(name = "Roommate Search", description = "Search for potential roommate profiles")
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer")
@SecurityRequirement(name = "bearerAuth")
public class SearchController {
    private final SearchService searchService;

    @GetMapping("/autocomplete")
    @Operation(summary = "Autocomplete search terms", description = "Returns matching address or search terms for the supplied query.")
    public ResponseEntity<Set<String>> autocompletion(
            @Parameter(description = "Search text to complete", required = true)
            @NonNull @RequestParam("q") String val){
        if(val.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        } else {
            log.info("Beginning autocompletion for {}",val);
            return ResponseEntity
                    .status(HttpStatus.OK)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(searchService.retrieveMatchedPatterns(val));
        }
    }

    @GetMapping("/find-roommates")
    @Operation(
            summary = "Find roommate profiles",
            description = "Searches with the configured MVP mode and returns a page of projected roommate profiles.")
    public ResponseEntity<?> findRoommates(
            @Parameter(description = "ID of the user performing the search", required = true)
            @RequestParam("id") String id,
            @Valid @ModelAttribute SearchRequest searchFields) {
        if (!Utils.idChecker(id)) {
            return ResponseEntity.status(400).body(null);
        } else {
            return ResponseEntity.ok(searchService.findRoommates(id,searchFields));
        }
    }
}
