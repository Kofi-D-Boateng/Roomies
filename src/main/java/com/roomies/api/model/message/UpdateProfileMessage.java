package com.roomies.api.model.message;

import com.mongodb.lang.NonNull;
import com.roomies.api.model.Roommate;

public record UpdateProfileMessage(@NonNull Roommate roommate) {}
