package com.veryplace.account.internal.persistence;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;
import lombok.RequiredArgsConstructor;

/** The look of the pages. */
@RequiredArgsConstructor
public enum Theme {
    LIGHT("light"),
    DARK("dark");

    // The API and the database use the same word.
    @JsonValue
    @EnumeratedValue
    private final String value;
}
