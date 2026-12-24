package com.veryplace.account.internal.shared;

/** Cleans text that a user typed. */
public final class UserInput {

    private UserInput() {}

    public static String removeSpacesAround(String text) {
        if (text == null) {
            return null;
        }

        // Copied text often has this special space, and strip() does not remove it.
        return text.replace('\u00a0', ' ').strip();
    }
}
