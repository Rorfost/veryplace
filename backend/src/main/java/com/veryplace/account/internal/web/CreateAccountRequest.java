package com.veryplace.account.internal.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record CreateAccountRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = NO_CONTROL_CHARACTERS, message = "must be on one line")
        String name,

        @NotNull @Size(max = 254) @Email(regexp = EMAIL) String email,

        @ValidPassword String password) {

    // Line breaks in a name could add extra lines to an email that we send.
    private static final String NO_CONTROL_CHARACTERS = "\\P{Cntrl}*";

    // Hibernate also accepts addresses without a dot, such as "raj@localhost", and quoted names with spaces.
    private static final String EMAIL = "[^\\s@]+@[^\\s@]+\\.[^\\s@]+";

    CreateAccountRequest {
        name = removeSpacesAround(name);
        email = removeSpacesAround(email);
    }

    private static String removeSpacesAround(String text) {
        if (text == null) {
            return null;
        }

        // Copied text often has this special space, and strip() does not remove it.
        return text.replace('\u00a0', ' ').strip();
    }

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "CreateAccountRequest[name=%s, email=%s]".formatted(name, email);
    }
}
