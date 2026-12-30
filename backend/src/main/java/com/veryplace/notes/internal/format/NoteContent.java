package com.veryplace.notes.internal.format;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The checked content of a note. {@link #read} is the only way to get one from a request.
 *
 * @param json the text with its format, such as headings and lists
 * @param text the same text without a format, with each paragraph on its own line
 */
public record NoteContent(String json, String text) {

    public static final int MAX_LENGTH = 100_000;

    public static final NoteContent EMPTY =
            new NoteContent("{\"type\":\"doc\",\"content\":[{\"type\":\"paragraph\"}]}", "");

    /**
     * @param sent what the editor of the website sends. Never trust it
     * @throws InvalidNoteException when it has a part that a note cannot have
     * @throws NoteTooLongException when the text is too long
     */
    public static NoteContent read(JsonNode sent) {
        return new NoteReader().read(sent);
    }

    /** PostgreSQL saves JSON with other spaces and in another order, so comparing the letters is not enough. */
    public boolean isSameAs(String savedJson) {
        return JsonMapper.shared().readTree(json).equals(JsonMapper.shared().readTree(savedJson));
    }

    /** The IDs of all pictures in a note. */
    public static Set<UUID> findPictures(String json) {
        return !json.contains(NoteReader.PICTURE_ID)
                ? Set.of()
                : JsonMapper.shared().readTree(json).findValues(NoteReader.PICTURE_ID).stream()
                        .map(id -> UUID.fromString(id.asString()))
                        .collect(Collectors.toSet());
    }

    /** Leaves out the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "NoteContent[hidden]";
    }
}
