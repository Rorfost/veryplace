package com.veryplace.account.internal.web;

/** Cleans text that a user typed. */
final class UserInput {

    private UserInput() {}

    static String removeSpacesAround(String text) {
        if (text == null) {
            return null;
        }

        // Copied text often has this special space, and strip() does not remove it.
        return text.replace('\u00a0', ' ').strip();
    }
}
