package com.veryplace.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UserInputTests {

    @Test
    void aTitleIsOnOneLine() {
        assertThat(UserInput.onOneLine("  Trip\r\nto\t\u00a0 Goa\u0000 \u0007 "))
                .isEqualTo("Trip to Goa");
        assertThat(UserInput.onOneLine(" \n ")).isNull();
        assertThat(UserInput.onOneLine(null)).isNull();
    }

    @Test
    void aLongTextStaysAsItIs() {
        var code = "\tif (a) {\r\n        b();\n\n}  \u001b[31m गोवा 👩‍👩‍👧 🌴 ";

        assertThat(UserInput.removeBrokenCharacters(code)).isEqualTo(code);
        assertThat(UserInput.removeBrokenCharacters(null)).isNull();
    }

    // PostgreSQL cannot save the first one, and the others cannot be part of a correct answer.
    @Test
    void removesWhatWeCannotSaveOrSend() {
        assertThat(UserInput.removeBrokenCharacters("a\u0000b\ud83dc\udf34d🌴")).isEqualTo("abcd🌴");
        assertThat(UserInput.onOneLine("a\ud83db")).isEqualTo("ab");
    }

    @Test
    void keepsTheLinesOfALongText() {
        assertThat(UserInput.onManyLines("  To the bank\r\n\nbefore\u0000 5  ")).isEqualTo("To the bank\r\n\nbefore 5");
        assertThat(UserInput.onManyLines(" \n ")).isNull();
        assertThat(UserInput.onManyLines(null)).isNull();
    }
}
