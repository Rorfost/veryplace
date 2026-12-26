package com.veryplace.files.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class FileNamesTests {

    @ParameterizedTest
    @ValueSource(
            strings = {"report.pdf", "Résumé & plan (1).pdf", "मेरी फ़ाइल.txt", "🌴 goa.jpg", ".gitignore", "a;b\"c.txt"
            })
    void keepsANormalName(String name) {
        assertThat(FileNames.ofUpload(name)).isEqualTo(name);
    }

    @ParameterizedTest
    @CsvSource({
        "C:\\Users\\Asha\\goa.jpg, goa.jpg",
        "/home/asha/goa.jpg, goa.jpg",
        "../../etc/passwd, passwd",
        "photos\\2026/goa.jpg, goa.jpg"
    })
    void removesTheFolders(String sent, String name) {
        assertThat(FileNames.ofUpload(sent)).isEqualTo(name);
    }

    @Test
    void removesCharactersThatNobodyCanSee() {
        assertThat(FileNames.ofUpload("  my\r\nreport\u0000.pdf ")).isEqualTo("my report.pdf");
    }

    /** Shown on a page, this name looks like "invoice-exe.pdf", but it is a program. */
    @Test
    void removesCharactersThatTurnTheTextAround() {
        assertThat(FileNames.ofUpload("invoice-\u202Efdp.exe")).isEqualTo("invoice-fdp.exe");
        assertThat(FileNames.clean("\u2066a\u2069.txt")).isEqualTo("a.txt");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  ", "photos/", "\u0000"})
    void givesANameToAFileWithoutOne(String sent) {
        assertThat(FileNames.ofUpload(sent)).isEqualTo("file");
    }

    /** The database counts an emoji as one character, and Java counts two. */
    @Test
    void makesAVeryLongNameShorter() {
        assertThat(FileNames.ofUpload("🌴".repeat(300))).isEqualTo("🌴".repeat(255));
        assertThat(FileNames.ofUpload("a".repeat(255))).hasSize(255);
    }
}
