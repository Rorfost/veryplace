package com.veryplace.notes.internal.format;

import tools.jackson.databind.json.JsonMapper;

/**
 * The content of a note.
 *
 * @param json the text with its format, such as headings and lists
 * @param text the same text without a format, with each paragraph on its own line
 */
public record NoteContent(String json, String text) {

    public static final int MAX_LENGTH = 100_000;

    public static final NoteContent EMPTY =
            new NoteContent("{\"type\":\"doc\",\"content\":[{\"type\":\"paragraph\"}]}", "");

    /** PostgreSQL saves JSON with other spaces and in another order, so comparing the letters is not enough. */
    public boolean isSameAs(String savedJson) {
        return JsonMapper.shared().readTree(json).equals(JsonMapper.shared().readTree(savedJson));
    }

    /** Leaves out the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "NoteContent[hidden]";
    }
}
