package com.veryplace.sharing.internal.texts;

import com.veryplace.common.UserInput;

/** The rules for the title and the content of a text. The database has the same limits. */
public final class TextRules {

    public static final int MAX_TITLE = 100;

    static final int MAX_CONTENT = 100_000;

    public static final String TITLE_MESSAGE = "must have at most 100 characters";

    static final String CONTENT_MESSAGE = "must have at most 100,000 characters";

    private TextRules() {}

    /** Spaces and line breaks stay, also at the start, because they are part of code. */
    public static String cleanContent(String typed) {
        return UserInput.removeBrokenCharacters(typed);
    }
}
