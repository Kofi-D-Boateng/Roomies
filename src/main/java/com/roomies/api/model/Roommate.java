package com.roomies.api.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIdentityInfo;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;
import com.roomies.api.enums.Rating;
import com.roomies.api.model.external.ip2location.GeolocationInformation;
import com.roomies.api.model.request.BlockRequest;

import lombok.Builder;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Builder
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonIdentityInfo(generator = ObjectIdGenerators.PropertyGenerator.class, property = "id")
@Document(collection = "Roommates")
public class Roommate {
    @Id
    private String id;
    private String oauthId;
    private String firstName;
    private String middleName;
    private String lastName;
    private String email;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private Long phoneNumber;
    private LocalDate dateOfBirth;
    /*
        Hashed representation of social security number which is to be verified
        against during specific actions.
     */
    private String socialSecurity;
    /*
        Hash which represents the profile picture saved in cloud storage
     */
    private String profilePicture;
    private String biography;
    private LocalDate availabilityDate;
    private boolean mfaActive;
    private boolean authorized;
    private Long profileDeletionDate;
    private Location location;
    private Demographic demographics;
    private Preference preference;
    private GeolocationInformation geolocationInformation;
    @Builder.Default
    private Collection<String> matchIds = new HashSet<>();
    @Builder.Default
    private Collection<BlockRequest> blockedUsers = new HashSet<>();
    @Builder.Default
    private Collection<String> viewersSet = new HashSet<>();
    @Builder.Default
    private Map<String, Rating> ratings = new ConcurrentHashMap<>();
}
