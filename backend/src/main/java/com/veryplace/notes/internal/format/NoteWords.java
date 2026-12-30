package com.veryplace.notes.internal.format;

import com.veryplace.collections.NewThing.Format;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/** Builds the content of a note out of a text that we have already. {@link NoteReader} still checks the result. */
public final class NoteWords {

    private static final String HEADING = "# ";
    private static final String BULLET = "- ";
    private static final String BOX = "[ ] ";

    private NoteWords() {}

    /** @param text {@code null} for an empty note */
    public static NoteContent toContent(String text, Format format) {
        if (text == null || text.isBlank()) {
            return NoteContent.EMPTY;
        }

        ObjectNode doc = part("doc");

        if (format == Format.CODE) {
            addText(childrenOf(doc).addObject().put("type", "codeBlock"), text);
        } else {
            text.lines().forEach(line -> addLine(childrenOf(doc), line, format == Format.SIMPLE));
        }

        return NoteContent.read(doc);
    }

    private static void addLine(ArrayNode blocks, String line, boolean isSimple) {
        if (isSimple && line.startsWith(HEADING)) {
            ObjectNode heading = blocks.addObject().put("type", "heading");
            heading.putObject("attrs").put("level", 2);
            addText(heading, line.substring(HEADING.length()));
        } else if (isSimple && line.startsWith(BULLET)) {
            addItem(blocks, "bulletList", "listItem", line.substring(BULLET.length()));
        } else if (isSimple && line.startsWith(BOX)) {
            addItem(blocks, "taskList", "taskItem", line.substring(BOX.length()));
        } else {
            addText(blocks.addObject().put("type", "paragraph"), line);
        }
    }

    /** Items that follow each other are in the same list. */
    private static void addItem(ArrayNode blocks, String listType, String itemType, String words) {
        boolean continues = !blocks.isEmpty()
                && listType.equals(blocks.get(blocks.size() - 1).path("type").asString(""));
        ObjectNode list = continues
                ? (ObjectNode) blocks.get(blocks.size() - 1)
                : blocks.addObject().put("type", listType);

        ObjectNode item = childrenOf(list).addObject().put("type", itemType);
        addText(childrenOf(item).addObject().put("type", "paragraph"), words);
    }

    private static void addText(ObjectNode block, String words) {
        if (!words.isEmpty()) {
            childrenOf(block).addObject().put("type", "text").put("text", words);
        }
    }

    private static ArrayNode childrenOf(ObjectNode block) {
        return block.has("content") ? (ArrayNode) block.get("content") : block.putArray("content");
    }

    private static ObjectNode part(String type) {
        return JsonNodeFactory.instance.objectNode().put("type", type);
    }
}
