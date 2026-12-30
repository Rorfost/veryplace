package com.veryplace.collections;

/**
 * Words that become a thing of a user, see {@link Things#make}.
 *
 * @param title {@code null} for none. Only a task always needs one
 * @param text {@code null} for none
 * @param format only for a note
 * @param url only for a bookmark
 */
public record NewThing(ThingKind kind, String title, String text, Format format, String url) {

    public enum Format {
        /** Every line stays exactly as it is. */
        PLAIN,
        /** The same, in a block of code. */
        CODE,
        /** Lines that start with "# ", "- " or "[ ] " become headings, lists and boxes to tick. */
        SIMPLE
    }

    public static NewThing note(String title, String text, Format format) {
        return new NewThing(ThingKind.NOTE, title, text, format, null);
    }

    public static NewThing task(String title, String description) {
        return new NewThing(ThingKind.TASK, title, description, null, null);
    }

    public static NewThing bookmark(String url, String title) {
        return new NewThing(ThingKind.BOOKMARK, title, null, null, url);
    }
}
