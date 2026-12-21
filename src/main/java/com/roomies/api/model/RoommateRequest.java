package com.roomies.api.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.roomies.api.enums.RequestStatus;
import lombok.Builder;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Builder
@Data
@Document(collection = "RoommateRequest")
@JsonIgnoreProperties(ignoreUnknown = true)
public class RoommateRequest {
    @Id
    private String id;
    private String requestedId;
    private String requestingUserId;
    private String message;
    private RequestStatus requestStatus;
    private Long creationTimestamp;
    private Long rejectionTimestamp;
    private Long acceptedTimestamp;
}


