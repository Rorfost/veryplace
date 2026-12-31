package com.veryplace.notes.internal.format;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.json.JsonMapper;

class NoteMarkdownTests {

    static Stream<Arguments> blocks() {
        String milk = item("listItem", paragraph(text("Milk")));

        return Stream.of(
                Arguments.of("two paragraphs", paragraph(text("One")) + "," + paragraph(text("Two")), "One\n\nTwo"),
                Arguments.of("an empty paragraph", paragraph(text("One")) + "," + block("paragraph", ""), "One"),
                Arguments.of("a heading", """
                        {"type": "heading", "attrs": {"level": 2}, "content": [%s, {"type": "hardBreak"}, %s]}
                        """.formatted(text("Goa"), text("2026")), "## Goa 2026"),
                Arguments.of(
                        "a list in a list",
                        block(
                                "bulletList",
                                item("listItem", paragraph(text("Food")) + "," + block("bulletList", milk)) + ","
                                        + milk),
                        "- Food\n  - Milk\n- Milk"),
                Arguments.of(
                        "a list that starts with 9",
                        """
                        {"type": "orderedList", "attrs": {"start": 9}, "content": [%s, %s]}
                        """.formatted(milk, item("listItem", paragraph(text("A")) + "," + paragraph(text("B")))),
                        "9. Milk\n10. A\n\n    B"),
                Arguments.of("tasks", """
                        {"type": "taskList", "content": [
                            {"type": "taskItem", "attrs": {"checked": true}, "content": [%s]},
                            {"type": "taskItem", "attrs": {"checked": false}, "content": [{"type": "paragraph"}]}
                        ]}
                        """.formatted(paragraph(text("Pack"))), "- [x] Pack\n- [ ]"),
                Arguments.of(
                        "a quote",
                        block("blockquote", paragraph(text("One")) + "," + paragraph(text("Two"))),
                        "> One\n>\n> Two"),
                Arguments.of(
                        "code", block("codeBlock", text("# no *format*\\n  a_b")), "```\n# no *format*\n  a_b\n```"),
                Arguments.of("code with a fence", block("codeBlock", text("```")), "````\n```\n````"),
                Arguments.of("a line", block("horizontalRule", ""), "---"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("blocks")
    void writesEveryKindOfBlock(String name, String content, String markdown) {
        assertThat(markdownOf(content)).isEqualTo(markdown);
    }

    static Stream<Arguments> words() {
        return Stream.of(
                Arguments.of(
                        text("a", "bold") + "," + text("b", "italic") + "," + text("c", "strike"), "**a***b*~~c~~"),
                Arguments.of(text("a", "underline") + "," + text(" b"), "<u>a</u> b"),
                // The space must leave the format.
                Arguments.of(text("a ") + "," + text(" b ", "bold") + "," + text("c"), "a  **b** c"),
                // Bold goes on while italic starts and ends in the middle.
                Arguments.of(
                        text("a ", "bold") + "," + text("b", "italic", "bold") + "," + text(" c", "bold"),
                        "**a *b* c**"),
                Arguments.of(text("a") + "," + text(" ", "bold") + "," + text("b"), "a b"),
                Arguments.of(text("x`y", "code") + "," + text(" z"), "``x`y`` z"),
                Arguments.of(text("`x`", "code"), "`` `x` ``"),
                Arguments.of(text("One") + ",{\"type\": \"hardBreak\"}," + text("Two"), "One  \nTwo"),
                Arguments.of(link("our site", "https://a.example/x"), "[our site](https://a.example/x)"),
                Arguments.of(link("wiki", "https://a.example/Goa_(state)"), "[wiki](<https://a.example/Goa_(state)>)"));
    }

    @ParameterizedTest
    @MethodSource("words")
    void writesTheFormatOfWords(String content, String markdown) {
        assertThat(markdownOf(paragraph(content))).isEqualTo(markdown);
    }

    /** The user typed only text, so it must look the same in another app. */
    @ParameterizedTest
    @CsvSource(
            quoteCharacter = '\'',
            value = {
                "2 * 3 * 4, 2 \\* 3 \\* 4",
                "my_file_name, my_file_name",
                "_private_, \\_private\\_",
                "[x], \\[x\\]",
                "a <b> c, a \\<b> c",
                "'# one', '\\# one'",
                "#goa, #goa",
                "- one, '\\- one'",
                "-5 degrees, -5 degrees",
                "---, \\---",
                "> one, '\\> one'",
                "1. one, '1\\. one'",
                "1.5 km, 1.5 km",
                "'    far', far"
            })
    void keepsSignsAsText(String typed, String markdown) {
        assertThat(markdownOf(paragraph(text(typed)))).isEqualTo(markdown);
    }

    /** So nobody adds a new part to the editor and forgets the export. */
    @Test
    void knowsEveryPartThatANoteCanHave() {
        for (String block : NoteReader.BLOCKS) {
            assertThat(markdownOf(block(block, ""))).as(block).isNotNull();
        }
    }

    private static String markdownOf(String content) {
        return NoteMarkdown.from("{\"type\": \"doc\", \"content\": [%s]}".formatted(content), "pictures/");
    }

    private static String paragraph(String content) {
        return block("paragraph", content);
    }

    private static String item(String type, String content) {
        return block(type, content);
    }

    private static String block(String type, String content) {
        return "{\"type\": \"%s\", \"content\": [%s]}".formatted(type, content);
    }

    private static String link(String words, String address) {
        return """
                {"type": "text", "text": "%s", "marks": [{"type": "link", "attrs": {"href": "%s"}}]}
                """.formatted(words, address);
    }

    /** @param words can have "\\n" for a new line */
    private static String text(String words, String... marks) {
        String list = Stream.of(marks)
                .map("{\"type\": \"%s\"}"::formatted)
                .reduce((a, b) -> a + "," + b)
                .orElse("");

        return "{\"type\": \"text\", \"text\": %s, \"marks\": [%s]}"
                .formatted(JsonMapper.shared().writeValueAsString(words.replace("\\n", "\n")), list);
    }
}
