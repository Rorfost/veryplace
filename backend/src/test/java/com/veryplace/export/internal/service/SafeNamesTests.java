package com.veryplace.export.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.export.ExportName;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SafeNamesTests {

    private final SafeNames names = new SafeNames();

    @ParameterizedTest
    @CsvSource(quoteCharacter = '`', textBlock = """
                    Goa,                notes/Goa.md
                    ../../etc/passwd,   notes/..-..-etc-passwd.md
                    ..,                 notes/Untitled.md
                    C:\\Users,          notes/C--Users.md
                    `Is it "good"?`,    notes/Is it -good--.md
                    con,                notes/_con.md
                    Lpt1.old,           notes/_Lpt1.old.md
                    Contact,            notes/Contact.md
                    `The end. .`,       notes/The end.md
                    गोवा की यात्रा,         notes/गोवा की यात्रा.md
                    """)
    void makesATitleSafe(String title, String path) {
        assertThat(names.choosePath(ExportName.in("notes", title, ".md"))).isEqualTo(path);
    }

    @Test
    void removesSignsThatTurnTheTextAround() {
        assertThat(names.choosePath(ExportName.ofFile("files", "invoice-\u202Efdp.exe")))
                .isEqualTo("files/invoice-fdp.exe");
    }

    @Test
    void neverUsesTheSamePathAgainAlsoWithOtherLetters() {
        assertThat(List.of(
                        names.choosePath(ExportName.ofFile("files", "Goa.pdf")),
                        names.choosePath(ExportName.ofFile("files", "goa.pdf")),
                        names.choosePath(ExportName.ofFile("files", "Goa.pdf")),
                        names.choosePath(ExportName.ofFile("files", "Goa (2).pdf"))))
                .containsExactly("files/Goa.pdf", "files/goa (2).pdf", "files/Goa (3).pdf", "files/Goa (2) (2).pdf");
    }

    /** No program could open a ZIP file where one path is a file and a folder. */
    @Test
    void neverGivesAFileAndAFolderTheSamePath() {
        assertThat(names.choosePath(ExportName.in("notes", "Goa", ".md"))).isEqualTo("notes/Goa.md");
        assertThat(names.choosePath(new ExportName(List.of("notes", "Goa.md"), "Plan", ".md")))
                .isEqualTo("notes/Goa.md (2)/Plan.md");

        assertThat(names.choosePath(new ExportName(List.of("notes", "Trip.md"), "Plan", ".md")))
                .isEqualTo("notes/Trip.md/Plan.md");
        assertThat(names.choosePath(ExportName.in("notes", "Trip", ".md"))).isEqualTo("notes/Trip (2).md");
    }

    @Test
    void shortensALongTitleAndKeepsWholeEmojis() {
        String path = names.choosePath(ExportName.in("notes", "\uD83C\uDFD6".repeat(200), ".md"));

        assertThat(path).isEqualTo("notes/" + "\uD83C\uDFD6".repeat(80) + ".md");
    }

    @Test
    void namesAnEmptyTitle() {
        assertThat(names.choosePath(ExportName.in("texts", null, ".txt"))).isEqualTo("texts/Untitled.txt");
    }

    @ParameterizedTest
    @CsvSource({
        "README,README",
        ".env,.env",
        "archive.tar.gz,archive.tar.gz",
        "Notes. What we saw in Goa,Notes. What we saw in Goa"
    })
    void keepsTheEndingOfAFile(String fileName, String path) {
        assertThat(names.choosePath(ExportName.ofFile("files", fileName))).isEqualTo("files/" + path);
    }
}
