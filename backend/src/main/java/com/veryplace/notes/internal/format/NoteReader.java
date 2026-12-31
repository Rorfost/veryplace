package com.veryplace.notes.internal.format;

import static java.util.Map.entry;

import com.veryplace.common.UserInput;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * Builds a clean copy of a note, out of parts that we know. Everything else never reaches the database, such as HTML,
 * a picture of another website or a link that starts a script.
 *
 * <p>The names of the parts come from Tiptap, the editor of the website. The website has the same list in
 * {@code note-extensions.ts}.
 */
class NoteReader {

    /** Nothing else in a note has this name, so it also finds the pictures of a saved note. */
    static final String PICTURE_ID = "pictureId";

    static final Set<String> BLOCKS = Set.of(
            "paragraph",
            "heading",
            "bulletList",
            "orderedList",
            "taskList",
            "blockquote",
            "codeBlock",
            "horizontalRule",
            "picture");

    private static final Set<String> WORDS = Set.of("text", "hardBreak");

    /** Each part, and what can be in it. */
    private static final Map<String, Set<String>> PARTS = Map.ofEntries(
            entry("doc", BLOCKS),
            entry("paragraph", WORDS),
            entry("heading", WORDS),
            entry("bulletList", Set.of("listItem")),
            entry("orderedList", Set.of("listItem")),
            entry("taskList", Set.of("taskItem")),
            entry("listItem", BLOCKS),
            entry("taskItem", BLOCKS),
            entry("blockquote", BLOCKS),
            entry("codeBlock", Set.of("text")),
            entry("horizontalRule", Set.of()),
            entry("picture", Set.of()),
            entry("text", Set.of()),
            entry("hardBreak", Set.of()));

    /** The editor cannot open a note when one of these is empty. */
    private static final Set<String> NEVER_EMPTY =
            Set.of("doc", "bulletList", "orderedList", "taskList", "listItem", "taskItem", "blockquote");

    /** Here, the editor needs a paragraph before everything else. */
    private static final Set<String> STARTS_WITH_PARAGRAPH = Set.of("listItem", "taskItem");

    private static final Set<String> SIMPLE_MARKS = Set.of("bold", "italic", "underline", "strike", "code");

    /** Lists in lists in lists. Nobody needs more, and a browser would get slow. */
    private static final int MAX_DEPTH = 100;

    private static final int MAX_HEADING = 3;
    private static final int MAX_LIST_START = 1_000_000;

    /** In pixels. */
    private static final int MAX_SIDE = 20_000;

    private static final int MAX_DESCRIPTION = 300;

    /** In the plain text, for a picture without a description. */
    private static final String PICTURE = "Picture";

    /** Only addresses that open a website, an email or a call. */
    private static final Pattern SAFE_LINK =
            Pattern.compile("(?:https?://|mailto:|tel:)[^\\s\\p{Cntrl}]{1,2000}", Pattern.CASE_INSENSITIVE);

    private final StringBuilder text = new StringBuilder();

    NoteContent read(JsonNode sent) {
        if (sent == null || !"doc".equals(typeOf(sent))) {
            throw new InvalidNoteException();
        }

        String json = copy(sent, "doc", 1).toString();
        String plainText = text.toString().strip();

        if (plainText.length() > NoteContent.MAX_LENGTH) {
            throw new NoteTooLongException();
        }

        return new NoteContent(json, plainText);
    }

    private ObjectNode copy(JsonNode part, String type, int depth) {
        if (depth > MAX_DEPTH) {
            throw new InvalidNoteException();
        }

        ObjectNode copy = JsonNodeFactory.instance.objectNode();
        copy.put("type", type);
        copyAttributes(part.path("attrs"), type, copy);

        ArrayNode children = JsonNodeFactory.instance.arrayNode();

        for (JsonNode child : part.path("content")) {
            String childType = typeOf(child);

            if (!PARTS.get(type).contains(childType)) {
                throw new InvalidNoteException();
            }

            if (childType.equals("text")) {
                copyText(child, children, type.equals("codeBlock"));
            } else {
                children.add(copy(child, childType, depth + 1));
            }
        }

        checkOrder(type, children);

        if (!children.isEmpty()) {
            copy.set("content", children);
        }

        if (type.equals("picture")) {
            text.append(copy.path("attrs").path("alt").asString(PICTURE)).append('\n');
        }

        if (type.equals("hardBreak") || PARTS.get(type).contains("text")) {
            text.append('\n');
        }

        return copy;
    }

    private static void copyAttributes(JsonNode sent, String type, ObjectNode copy) {
        switch (type) {
            case "heading" -> copy.putObject("attrs").put("level", numberFrom(sent.path("level"), MAX_HEADING));
            case "orderedList" -> {
                // The editor leaves it out for a normal list that starts with 1.
                if (sent.has("start")) {
                    copy.putObject("attrs").put("start", numberFrom(sent.path("start"), MAX_LIST_START));
                }
            }
            case "taskItem" ->
                copy.putObject("attrs").put("checked", sent.path("checked").asBoolean(false));
            case "picture" -> copyPicture(sent, copy.putObject("attrs"));
            default -> {
                // The other parts have nothing that we keep.
            }
        }
    }

    /** Only the ID of our own picture. With an address, another website would learn when somebody reads the note. */
    private static void copyPicture(JsonNode sent, ObjectNode copy) {
        try {
            copy.put(
                    PICTURE_ID,
                    UUID.fromString(sent.path(PICTURE_ID).asString("")).toString());
        } catch (IllegalArgumentException exception) {
            throw new InvalidNoteException();
        }

        copy.put("width", numberFrom(sent.path("width"), MAX_SIDE));
        copy.put("height", numberFrom(sent.path("height"), MAX_SIDE));

        String description = UserInput.onOneLine(sent.path("alt").asString(null));

        if (description != null) {
            copy.put("alt", description.substring(0, Math.min(description.length(), MAX_DESCRIPTION)));
        }
    }

    private static int numberFrom(JsonNode sent, int max) {
        if (!sent.isInt() || sent.asInt() < 1 || sent.asInt() > max) {
            throw new InvalidNoteException();
        }

        return sent.asInt();
    }

    private void copyText(JsonNode sent, ArrayNode siblings, boolean isCode) {
        JsonNode typed = sent.path("text");

        if (!typed.isString()) {
            throw new InvalidNoteException();
        }

        String clean = UserInput.removeBrokenCharacters(typed.asString());

        // The editor cannot open a note with an empty text in it.
        if (clean.isEmpty()) {
            return;
        }

        ObjectNode copy = siblings.addObject().put("type", "text").put("text", clean);
        ArrayNode marks = isCode ? JsonNodeFactory.instance.arrayNode() : copyMarks(sent.path("marks"));

        if (!marks.isEmpty()) {
            copy.set("marks", marks);
        }

        text.append(clean);
    }

    /** A mark is the format of some words, such as bold. */
    private static ArrayNode copyMarks(JsonNode sent) {
        ArrayNode marks = JsonNodeFactory.instance.arrayNode();
        Set<String> known = new HashSet<>();

        for (JsonNode mark : sent) {
            String type = typeOf(mark);

            if (!SIMPLE_MARKS.contains(type) && !type.equals("link")) {
                throw new InvalidNoteException();
            }

            String address = mark.path("attrs").path("href").asString("");

            // The words of an unsafe link stay, but without the link.
            if (type.equals("link") && !SAFE_LINK.matcher(address).matches()) {
                continue;
            }

            if (known.add(type)) {
                ObjectNode copy = marks.addObject().put("type", type);

                if (type.equals("link")) {
                    copy.putObject("attrs").put("href", UserInput.removeBrokenCharacters(address));
                }
            }
        }

        return marks;
    }

    private static void checkOrder(String type, ArrayNode children) {
        if (children.isEmpty()) {
            if (NEVER_EMPTY.contains(type)) {
                throw new InvalidNoteException();
            }
        } else if (STARTS_WITH_PARAGRAPH.contains(type)
                && !typeOf(children.get(0)).equals("paragraph")) {
            throw new InvalidNoteException();
        }
    }

    private static String typeOf(JsonNode part) {
        return part.path("type").asString("");
    }
}
