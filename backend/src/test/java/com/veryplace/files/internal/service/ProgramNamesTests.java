package com.veryplace.files.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProgramNamesTests {

    @ParameterizedTest
    @ValueSource(
            strings = {
                "game.exe",
                "GAME.EXE",
                "invoice.pdf.exe",
                "game.exe.",
                "game.exe . .",
                "photo.jpg.lnk",
                "setup.MSI",
                "app.apk",
                "disk.iso",
                "script.js",
                "ex.ex_",
                ".bat"
            })
    void knowsPrograms(String name) {
        assertThat(ProgramNames.isProgram(name)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "goa.jpg",
                "report.exe.pdf",
                "exe",
                "notes about exe",
                "photos.zip",
                "Makefile",
                "data.json",
                "यात्रा.docx",
                "..."
            })
    void letsNormalFilesThrough(String name) {
        assertThat(ProgramNames.isProgram(name)).isFalse();
    }
}
