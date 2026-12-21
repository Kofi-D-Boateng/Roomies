package com.roomies.api.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Document(collection = "verification")
public class AccountValidation {
    @Id
    private String id;

    private String userId;

    private String verificationToken;

    private Long validFor;

    private Long verifiedAt;
}
