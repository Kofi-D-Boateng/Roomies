package com.roomies.api.model.response;

import org.apache.commons.lang3.tuple.Pair;

import com.roomies.api.model.Roommate;

import java.util.Optional;

public record LoginResult(Roommate roommate, Optional<Pair<String, String>> tokens) {
}
