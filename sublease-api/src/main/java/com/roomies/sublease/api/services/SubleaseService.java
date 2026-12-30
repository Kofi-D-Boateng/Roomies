package com.roomies.sublease.api.services;

import java.util.Collection;
import java.util.Collections;

import org.springframework.stereotype.Service;

import com.mongodb.lang.NonNull;
import com.roomies.sublease.api.enums.AvailabilityStatus;
import com.roomies.sublease.api.model.SubleaseCreationRequest;
import com.roomies.sublease.api.model.SubleaseRequest;
import com.roomies.sublease.api.model.SubleaseSearchRequest;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class SubleaseService {

    public void createSublease(@NonNull SubleaseCreationRequest request) {
        // Implementation for creating a sublease
    }

    public void updateSublease(@NonNull String id, @NonNull AvailabilityStatus status) {
        // Implementation for updating a sublease
    }

    public void requestSublease(@NonNull SubleaseRequest request) {
        // Implementation for requesting a sublease
    }

    public void updateSubleaseRequest(@NonNull String id, @NonNull SubleaseRequest request) {
        // Implementation for updating a sublease request
    }

    public Collection<?> getAllAvailableSubleases(@NonNull SubleaseSearchRequest request) {
        // Implementation for retrieving all available subleases based on search
        // criteria
        return Collections.emptyList();
    }

    public Object getSubleaseById(@NonNull String id) {
        // Implementation for retrieving a sublease by ID
        return null;
    }
}
