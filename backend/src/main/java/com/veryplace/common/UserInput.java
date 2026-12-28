package com.veryplace.common;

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

    /**
     * For names and titles. Copied text can have line breaks, and characters that nobody can see. Returns {@code null}
     * when nothing is left, because an empty title is no title.
     */
    public static String onOneLine(String text) {
        if (text == null) {
            return null;
        }

        String line = removeBrokenCharacters(text)
                .replaceAll("(?U)[\\s\\p{Cntrl}]+", " ")
                .strip();

        return line.isEmpty() ? null : line;
    }

    /** For a description. Returns {@code null} when nothing is left, because an empty description is no description. */
    public static String onManyLines(String text) {
        String clean = removeSpacesAround(removeBrokenCharacters(text));

        return clean == null || clean.isEmpty() ? null : clean;
    }

    /**
     * For long text that must stay as it is. Removes only what we cannot save or send: the character with the number 0,
     * and half of an emoji. Nobody can type or see them, but a copied file can have them.
     */
    public static String removeBrokenCharacters(String text) {
        if (text == null) {
            return null;
        }

        return text.replaceAll("[\\x00\\p{Cs}]", "");
    }
}
