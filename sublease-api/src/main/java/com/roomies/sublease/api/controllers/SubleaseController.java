package com.roomies.sublease.api.controllers;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.roomies.sublease.api.model.SubleaseCreationRequest;
import com.roomies.sublease.api.model.SubleaseRequest;
import com.roomies.sublease.api.model.SubleaseSearchRequest;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping(path = "/api/v1/sublease")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class SubleaseController {

    @GetMapping
    public ResponseEntity<?> getSubleaseById(@RequestParam String id) {
        // Implementation for retrieving a sublease by ID
        return ResponseEntity.ok().build();
    }

    @GetMapping("/search")
    public ResponseEntity<?> getAllAvailableSubleases(@RequestBody SubleaseSearchRequest request) {
        // Implementation for searching subleases based on criteria
        return ResponseEntity.ok().build();
    }

    @PostMapping("/create")
    public ResponseEntity<?> createSublease(@RequestBody SubleaseCreationRequest request) {
        // Implementation for creating a new sublease
        return ResponseEntity.ok().build();
    }

    @PutMapping("/update")
    public ResponseEntity<?> updateSublease(@RequestParam String id, @RequestBody SubleaseRequest request) {
        // Implementation for updating an existing sublease
        return ResponseEntity.ok().build();
    }

    @PostMapping("/request")
    public ResponseEntity<?> requestSublease(@RequestBody SubleaseRequest request) {
        // Implementation for requesting a sublease
        return ResponseEntity.ok().build();
    }

    @PutMapping("/request/update")
    public ResponseEntity<?> updateSubleaseRequest(@RequestParam String id, @RequestBody SubleaseRequest request) {
        // Implementation for updating an existing sublease request
        return ResponseEntity.ok().build();
    }
}
