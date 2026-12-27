package com.veryplace.notes.internal.web;

/** The rules for a note. The database has the same limit for the title. */
final class NoteRules {

    static final int MAX_TITLE = 200;
    static final String TITLE_MESSAGE = "must have at most 200 characters";

    static final int MAX_TAGS = 20;
    static final String TAGS_MESSAGE = "must have at most 20 tags";

    /** For the API contract. Our own code checks the parts of a note, see {@code NoteReader}. */
    static final String CONTENT =
            "The text with its format, as JSON of the Tiptap editor. It can have paragraphs, headings (level 1 to 3),"
                    + " lists, checklists, quotes, code, lines and links.";

    private NoteRules() {}
}
