package com.roomies.api.model;

import com.roomies.api.enums.Gender;
import com.roomies.api.enums.Race;
import lombok.Builder;
import lombok.Data;

@Builder
@Data
public class Demographic {
    private Race race;
    private Integer age;
    private Gender gender;
    private String occupation;
}
