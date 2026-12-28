package com.veryplace.search;

import java.util.regex.Pattern;

/** The part of a text that shows the user where a found word is. */
public final class FoundText {

    /** How much text the word has before it. */
    public static final int BEFORE_THE_WORD = 30;

    /** At the start of a part that begins in the middle of a text. It is shorter than what comes before the found word. */
    private static final Pattern CUT_WORD = Pattern.compile("^\\S{0,%d}\\s+".formatted(BEFORE_THE_WORD - 1));

    private FoundText() {}

    /**
     * @param part starts {@link #BEFORE_THE_WORD} letters before the found word, so maybe in the middle of another one
     * @param foundAt the place of the found word in the whole text. 0 when no word is there
     * @return {@code null} when no word is there
     */
    public static String of(String part, int foundAt) {
        if (foundAt == 0) {
            return null;
        }

        boolean isTheStart = foundAt <= BEFORE_THE_WORD + 1;

        return isTheStart ? part : "…" + CUT_WORD.matcher(part).replaceFirst("");
    }
}
