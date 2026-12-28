package com.veryplace.notes.internal.format;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Nothing reaches the database that our editor could not make. */
class NoteReaderTests {

    private static final JsonMapper JSON = new JsonMapper();

    @Test
    void keepsEveryPartThatWeKnow() {
        String note = doc("""
                {"type": "heading", "attrs": {"level": 2}, "content": [{"type": "text", "text": "Trip"}]},
                {"type": "paragraph", "content": [
                    {"type": "text", "text": "Buy "},
                    {"type": "text", "text": "tickets", "marks": [
                        {"type": "bold"}, {"type": "italic"}, {"type": "underline"}, {"type": "strike"},
                        {"type": "code"}, {"type": "link", "attrs": {"href": "https://example.com/a?b=c#d"}}]},
                    {"type": "hardBreak"},
                    {"type": "text", "text": "today"}]},
                {"type": "taskList", "content": [
                    {"type": "taskItem", "attrs": {"checked": true}, "content": [
                        {"type": "paragraph", "content": [{"type": "text", "text": "Passport"}]}]},
                    {"type": "taskItem", "attrs": {"checked": false}, "content": [{"type": "paragraph"}]}]},
                {"type": "bulletList", "content": [
                    {"type": "listItem", "content": [
                        {"type": "paragraph", "content": [{"type": "text", "text": "Goa"}]},
                        {"type": "orderedList", "attrs": {"start": 3}, "content": [
                            {"type": "listItem", "content": [
                                {"type": "paragraph", "content": [{"type": "text", "text": "Beach"}]}]}]}]}]},
                {"type": "blockquote", "content": [
                    {"type": "paragraph", "content": [{"type": "text", "text": "Go now"}]}]},
                {"type": "horizontalRule"},
                {"type": "codeBlock", "content": [{"type": "text", "text": "a {\\n    b\\n}"}]}
                """);

        NoteContent content = read(note);

        assertThat(JSON.readTree(content.json())).isEqualTo(JSON.readTree(note));
        assertThat(content.text()).isEqualTo("Trip\nBuy tickets\ntoday\nPassport\n\nGoa\nBeach\nGo now\na {\n    b\n}");
    }

    @Test
    void theEmptyNoteIsCorrectToo() {
        assertThat(read(NoteContent.EMPTY.json())).isEqualTo(NoteContent.EMPTY);
    }

    static Stream<Arguments> unknownParts() {
        return Stream.of(
                        "null",
                        "\"<b>Hello</b>\"",
                        "[]",
                        "{}",
                        "{\"type\": \"paragraph\"}",
                        "{\"type\": \"doc\"}",
                        doc("{\"type\": \"image\", \"attrs\": {\"src\": \"https://example.com/a.png\"}}"),
                        doc("{\"type\": \"iframe\"}"),
                        doc("{\"text\": \"no type\"}"),
                        doc("{\"type\": \"text\", \"text\": \"not in a paragraph\"}"),
                        doc("{\"type\": \"listItem\", \"content\": [{\"type\": \"paragraph\"}]}"),
                        doc("{\"type\": \"bulletList\"}"),
                        doc("{\"type\": \"bulletList\", \"content\": [{\"type\": \"listItem\"}]}"),
                        doc("{\"type\": \"bulletList\", \"content\": [{\"type\": \"listItem\","
                                + " \"content\": [{\"type\": \"horizontalRule\"}]}]}"),
                        doc("{\"type\": \"paragraph\", \"content\": [{\"type\": \"paragraph\"}]}"),
                        doc("{\"type\": \"paragraph\", \"content\": [{\"type\": \"text\"}]}"),
                        doc("{\"type\": \"paragraph\", \"content\": [{\"type\": \"text\", \"text\": 5}]}"),
                        doc(paragraph("Hello", "{\"type\": \"textStyle\"}")),
                        doc("{\"type\": \"heading\"}"),
                        doc("{\"type\": \"heading\", \"attrs\": {\"level\": 4}}"),
                        doc("{\"type\": \"heading\", \"attrs\": {\"level\": \"1\"}}"),
                        doc("{\"type\": \"orderedList\", \"attrs\": {\"start\": -1}, \"content\": ["
                                + "{\"type\": \"listItem\", \"content\": [{\"type\": \"paragraph\"}]}]}"))
                .map(Arguments::of);
    }

    @ParameterizedTest
    @MethodSource("unknownParts")
    void refusesEverythingElse(String note) {
        assertThatThrownBy(() -> read(note)).isInstanceOf(InvalidNoteException.class);
    }

    @Test
    void forgetsAttributesThatWeDoNotKnow() {
        String note = doc("""
                {"type": "paragraph", "attrs": {"style": "color: red", "onclick": "alert(1)"}, "id": "x", "content": [
                    {"type": "text", "text": "Hello", "marks": [
                        {"type": "link", "attrs": {"href": "https://example.com", "target": "_self", "class": "x"}}]}]}
                """);

        assertThat(JSON.readTree(read(note).json()))
                .isEqualTo(JSON.readTree(doc(paragraph("Hello", link("https://example.com")))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://example.com", "HTTP://example.com/ü", "mailto:asha@example.com", "tel:+911234567"})
    void keepsASafeLink(String address) {
        assertThat(read(doc(paragraph("Hello", link(address)))).json()).contains(address);
    }

    /** The words stay, so nobody loses a text because of a strange link. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "javascript:alert(1)",
                "JavaScript:alert(1)",
                " javascript:alert(1)",
                "java\\nscript:alert(1)",
                "data:text/html,<script>alert(1)</script>",
                "vbscript:x",
                "file:///etc/passwd",
                "//example.com",
                "/settings",
                "https://exa mple.com",
                "https://example.com/\\u0000",
                "https://",
                ""
            })
    void removesAnUnsafeLinkButKeepsItsWords(String address) {
        assertThat(JSON.readTree(read(doc(paragraph("Hello", link(address)))).json()))
                .isEqualTo(JSON.readTree(
                        doc("{\"type\": \"paragraph\", \"content\": [{\"type\": \"text\", \"text\": \"Hello\"}]}")));
    }

    /** PostgreSQL cannot save them, and the editor cannot open a note with an empty text. */
    @Test
    void removesBrokenCharacters() {
        NoteContent content = read(doc("{\"type\": \"paragraph\", \"content\": ["
                + "{\"type\": \"text\", \"text\": \"\\u0000\"}, {\"type\": \"text\", \"text\": \"a\\ud83cb\"}]}"));

        assertThat(content.text()).isEqualTo("ab");
        assertThat(JSON.readTree(content.json()).at("/content/0/content")).hasSize(1);
    }

    @Test
    void acceptsExactlyTheLongestText() {
        assertThat(read(doc(paragraph("a".repeat(100_000)))).text()).hasSize(100_000);

        assertThatThrownBy(() -> read(doc(paragraph("a".repeat(100_001))))).isInstanceOf(NoteTooLongException.class);
    }

    @Test
    void refusesANoteThatIsTooDeep() {
        String quotes = "{\"type\": \"blockquote\", \"content\": [";

        assertThat(read(doc(quotes.repeat(90) + paragraph("deep") + "]}".repeat(90)))
                        .text())
                .isEqualTo("deep");
        assertThatThrownBy(() -> read(doc(quotes.repeat(110) + paragraph("deep") + "]}".repeat(110))))
                .isInstanceOf(InvalidNoteException.class);
    }

    private static NoteContent read(String note) {
        JsonNode sent = JSON.readTree(note);

        return NoteContent.read(sent);
    }

    private static String doc(String parts) {
        return "{\"type\": \"doc\", \"content\": [" + parts + "]}";
    }

    private static String paragraph(String text) {
        return "{\"type\": \"paragraph\", \"content\": [{\"type\": \"text\", \"text\": \"%s\"}]}".formatted(text);
    }

    private static String paragraph(String text, String mark) {
        return "{\"type\": \"paragraph\", \"content\": [{\"type\": \"text\", \"text\": \"%s\", \"marks\": [%s]}]}"
                .formatted(text, mark);
    }

    private static String link(String address) {
        return "{\"type\": \"link\", \"attrs\": {\"href\": \"%s\"}}".formatted(address);
    }
}
