package com.veryplace.tags.internal.web;

import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The same for a new tag and for a new name. */
record TagRequest(
        @NotBlank @Size(max = 40, message = "must have at most 40 characters")
        String name) {

    TagRequest {
        name = UserInput.onOneLine(withoutHash(name));
    }

    /** Many people write "#work", and mean the tag "work". */
    private static String withoutHash(String name) {
        return name == null ? null : name.strip().replaceFirst("^#+", "");
    }
}
