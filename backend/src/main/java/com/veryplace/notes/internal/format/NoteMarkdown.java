package com.veryplace.notes.internal.format;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Turns the content of a note into Markdown, because many other apps can open it. {@link NoteReader} has the list of all
 * parts.
 */
public final class NoteMarkdown {

    /** Other apps would see a list, a heading or a quote in them, but the user typed only text. */
    private static final Pattern LOOKS_LIKE_A_BLOCK =
            Pattern.compile("^(?:[-+](?=\\s|$)|#{1,6}(?=\\s|$)|>|-{3,}$|=+$)");

    private static final Pattern LOOKS_LIKE_A_NUMBER = Pattern.compile("^(\\d{1,9})([.)])(?=\\s|$)");

    private static final Pattern BACKTICKS = Pattern.compile("`+");

    private final String pictures;

    private NoteMarkdown(String pictures) {
        this.pictures = pictures;
    }

    /**
     * @param json from {@link NoteContent#json}
     * @param pictures where the pictures are, such as "pictures/". Each one has its ID as its name
     */
    public static String from(String json, String pictures) {
        return new NoteMarkdown(pictures).write(json);
    }

    private String write(String json) {
        return String.join("\n", blocksIn(JsonMapper.shared().readTree(json)));
    }

    private List<String> blocksIn(JsonNode parent) {
        List<String> lines = new ArrayList<>();

        for (JsonNode block : parent.path("content")) {
            List<String> next = linesOf(block);

            if (next.isEmpty()) {
                continue;
            }

            // A list in a list stays close to its item. Everything else needs an empty line before it.
            if (!lines.isEmpty() && !(isItem(parent) && isList(block))) {
                lines.add("");
            }

            lines.addAll(next);
        }

        return lines;
    }

    private List<String> linesOf(JsonNode block) {
        return switch (typeOf(block)) {
            case "paragraph" -> paragraph(block);
            case "heading" -> heading(block);
            case "bulletList" -> list(block, _ -> "- ");
            case "orderedList" -> list(block, index -> firstNumberOf(block) + index + ". ");
            case "taskList" -> list(block, index -> isChecked(block, index) ? "- [x] " : "- [ ] ");
            case "blockquote" -> quote(block);
            case "codeBlock" -> code(block);
            case "horizontalRule" -> List.of("---");
            case "picture" -> List.of(picture(block.path("attrs")));
            default -> throw new IllegalStateException("A note cannot have this part");
        };
    }

    private static List<String> paragraph(JsonNode block) {
        String words = MarkdownWords.in(block);

        return words.isEmpty()
                ? List.of()
                : words.lines().map(NoteMarkdown::keepAsText).toList();
    }

    private static List<String> heading(JsonNode block) {
        // A heading has only one line in Markdown.
        String words = MarkdownWords.in(block).replaceAll("\\s*\\n\\s*", " ");

        return words.isEmpty()
                ? List.of()
                : List.of("#".repeat(block.path("attrs").path("level").asInt(1)) + " " + words);
    }

    /** @param startOf what stands before the item with this index */
    private List<String> list(JsonNode block, IntFunction<String> startOf) {
        List<String> lines = new ArrayList<>();
        int index = 0;

        for (JsonNode item : block.path("content")) {
            String start = startOf.apply(index++);
            List<String> content = blocksIn(item);

            if (content.isEmpty()) {
                lines.add(start.strip());
                continue;
            }

            // The box of a task is a part of its text, so the next lines start below the box.
            String space = " ".repeat(start.startsWith("-") ? 2 : start.length());

            lines.add(start + content.getFirst());
            content.stream()
                    .skip(1)
                    .map(line -> line.isEmpty() ? "" : space + line)
                    .forEach(lines::add);
        }

        return lines;
    }

    private List<String> quote(JsonNode block) {
        return blocksIn(block).stream()
                .map(line -> line.isEmpty() ? ">" : "> " + line)
                .toList();
    }

    private String picture(JsonNode picture) {
        String description = picture.path("alt").asString("").replaceAll("[\\[\\]\\\\]", " ");

        return "![%s](%s%s.jpg)"
                .formatted(
                        description,
                        pictures,
                        picture.path(NoteReader.PICTURE_ID).asString());
    }

    private static List<String> code(JsonNode block) {
        var text = new StringBuilder();
        block.path("content").forEach(part -> text.append(part.path("text").asString()));

        // It must be longer than all of them in the code itself.
        String fence = "`".repeat(Math.max(3, longestBackticks(text.toString()) + 1));

        List<String> lines = new ArrayList<>();
        lines.add(fence);
        text.toString().lines().forEach(lines::add);
        lines.add(fence);

        return lines;
    }

    static int longestBackticks(String text) {
        return BACKTICKS
                .matcher(text)
                .results()
                .mapToInt(found -> found.group().length())
                .max()
                .orElse(0);
    }

    private static String keepAsText(String line) {
        // Four spaces at the start would make it code.
        String text = line.stripLeading();

        if (LOOKS_LIKE_A_BLOCK.matcher(text).find()) {
            return "\\" + text;
        }

        return LOOKS_LIKE_A_NUMBER.matcher(text).replaceFirst("$1\\\\$2");
    }

    private static int firstNumberOf(JsonNode list) {
        return list.path("attrs").path("start").asInt(1);
    }

    private static boolean isChecked(JsonNode list, int index) {
        return list.path("content").path(index).path("attrs").path("checked").asBoolean(false);
    }

    private static boolean isItem(JsonNode block) {
        return typeOf(block).equals("listItem") || typeOf(block).equals("taskItem");
    }

    private static boolean isList(JsonNode block) {
        return typeOf(block).endsWith("List");
    }

    private static String typeOf(JsonNode block) {
        return block.path("type").asString("");
    }
}
