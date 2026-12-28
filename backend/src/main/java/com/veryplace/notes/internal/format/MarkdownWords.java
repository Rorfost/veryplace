package com.veryplace.notes.internal.format;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;

/**
 * Writes the words of one paragraph, with their format.
 *
 * <p>In Markdown, "**bold **" is not bold, because of the space. So a space always waits until we know if the format ends
 * before it.
 */
class MarkdownWords {

    /** From the outside to the inside. {@code code} is missing, because nothing can be inside of it. */
    private static final List<String> MARKS = List.of("link", "bold", "italic", "strike", "underline");

    /** The sign between two letters, such as in "my_file", means nothing. */
    private static final String SIGNS = "[\\\\`*~\\[\\]<]|(?<!\\w)_|_(?!\\w)";

    private static final String LINE_BREAK = "  \n";

    private final StringBuilder text = new StringBuilder();
    private final List<JsonNode> openMarks = new ArrayList<>();
    private String waitingSpace = "";

    static String in(JsonNode block) {
        var words = new MarkdownWords();

        block.path("content").forEach(words::add);
        words.closeMarks(0);

        return words.text.toString();
    }

    private void add(JsonNode word) {
        if (word.path("type").asString("").equals("hardBreak")) {
            waitingSpace += LINE_BREAK;
            return;
        }

        String typed = word.path("text").asString("");

        if (typed.isBlank()) {
            waitingSpace += typed;
            return;
        }

        List<JsonNode> marks = marksOf(word);

        closeMarks(countSame(marks));
        text.append(waitingSpace).append(typed, 0, typed.indexOf(typed.stripLeading()));
        marks.stream().skip(openMarks.size()).forEach(this::open);

        text.append(isCode(word) ? code(typed.strip()) : typed.strip().replaceAll(SIGNS, "\\\\$0"));
        waitingSpace = typed.substring(typed.stripTrailing().length());
    }

    private void open(JsonNode mark) {
        openMarks.add(mark);
        text.append(startOf(mark));
    }

    /** @param keep how many of them stay open */
    private void closeMarks(int keep) {
        while (openMarks.size() > keep) {
            text.append(endOf(openMarks.removeLast()));
        }
    }

    private int countSame(List<JsonNode> marks) {
        int same = 0;

        while (same < Math.min(marks.size(), openMarks.size())
                && marks.get(same).equals(openMarks.get(same))) {
            same++;
        }

        return same;
    }

    private static List<JsonNode> marksOf(JsonNode word) {
        List<JsonNode> sorted = new ArrayList<>();

        for (String type : MARKS) {
            for (JsonNode mark : word.path("marks")) {
                if (typeOf(mark).equals(type)) {
                    sorted.add(mark);
                }
            }
        }

        return sorted;
    }

    private static boolean isCode(JsonNode word) {
        return word.path("marks").valueStream().anyMatch(mark -> typeOf(mark).equals("code"));
    }

    private static String code(String typed) {
        String ticks = "`".repeat(NoteMarkdown.longestBackticks(typed) + 1);
        String space = typed.startsWith("`") || typed.endsWith("`") ? " " : "";

        return ticks + space + typed + space + ticks;
    }

    private static String startOf(JsonNode mark) {
        return switch (typeOf(mark)) {
            case "link" -> "[";
            case "underline" -> "<u>";
            default -> signOf(mark);
        };
    }

    private static String endOf(JsonNode mark) {
        return switch (typeOf(mark)) {
            case "link" -> "](" + addressOf(mark) + ")";
            case "underline" -> "</u>";
            default -> signOf(mark);
        };
    }

    private static String signOf(JsonNode mark) {
        return switch (typeOf(mark)) {
            case "bold" -> "**";
            case "italic" -> "*";
            default -> "~~";
        };
    }

    private static String addressOf(JsonNode link) {
        String address =
                link.path("attrs").path("href").asString("").replace("<", "%3C").replace(">", "%3E");

        // Otherwise the first ")" in the address would end the link.
        return address.matches(".*[()].*") ? "<" + address + ">" : address;
    }

    private static String typeOf(JsonNode mark) {
        return mark.path("type").asString("");
    }
}
