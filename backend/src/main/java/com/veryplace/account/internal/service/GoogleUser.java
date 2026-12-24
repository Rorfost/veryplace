package com.veryplace.account.internal.service;

import java.util.Locale;

/**
 * What Google tells us about the person who logged in.
 *
 * @param id never changes, but the email can
 * @param email can be missing
 * @param workspace the domain of the company or school that manages this Google account. Missing for private accounts
 * @param name can be missing
 */
public record GoogleUser(String id, String email, boolean isEmailVerified, String workspace, String name) {

    private static final int LONGEST_NAME = 100;

    /**
     * True when Google runs this mailbox, so the person surely owns it now.
     *
     * <p>A Google account can also use an address from another service. Google checked it only once, and it may belong to
     * someone else today.
     */
    boolean surelyOwnsEmail() {
        return isEmailVerified && (email.toLowerCase(Locale.ROOT).endsWith("@gmail.com") || workspace != null);
    }

    /** The name in the form that our database accepts. Uses the start of the email when there is no name. */
    String accountName() {
        String cleanName = name == null ? "" : onOneLine(name);
        String chosenName = cleanName.isEmpty() ? email.substring(0, email.indexOf('@')) : cleanName;

        // Counts letters like the database. Java counts some of them, such as an emoji, as two.
        return chosenName
                .codePoints()
                .limit(LONGEST_NAME)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }

    // Line breaks in a name could add extra lines to an email that we send.
    private static String onOneLine(String text) {
        return text.replaceAll("(?U)[\\s\\p{Cntrl}]+", " ").strip();
    }
}
