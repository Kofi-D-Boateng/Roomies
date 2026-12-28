package com.roomies.api.model;

import com.roomies.api.enums.Gender;
import com.roomies.api.enums.MultiFactorVerificationType;
import com.roomies.api.enums.OAuthType;
import com.roomies.api.enums.Race;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class Preference {
    private OAuthType oAuthType;
    private MultiFactorVerificationType multiFactorVerificationType;
    private Set<Gender> genders;
    private Set<Race> races;
}
