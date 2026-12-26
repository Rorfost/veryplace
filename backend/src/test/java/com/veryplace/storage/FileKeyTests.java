package com.veryplace.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class FileKeyTests {

    @Test
    void everyNewKeyIsDifferent() {
        var keys = IntStream.range(0, 1000).mapToObj(number -> FileKey.create()).toList();

        assertThat(keys).doesNotHaveDuplicates();
    }

    @Test
    void aSavedKeyCanBeReadAgain() {
        FileKey key = FileKey.create();

        assertThat(new FileKey(key.value())).isEqualTo(key);
    }

    // A key becomes a part of an address, so a strange one could point to another file.
    @ParameterizedTest
    @NullSource
    @ValueSource(
            strings = {
                "",
                "report.pdf",
                "../0123456789abcdef0123456789abc",
                "0123456789abcdef0123456789abcde",
                "0123456789abcdef0123456789abcdef0",
                "0123456789ABCDEF0123456789ABCDEF",
                "0123456789abcdef0123456789abcde?",
                "0123456789abcdef0123456789abcdef\n"
            })
    void refusesEverythingThatIsNotOurOwnKey(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new FileKey(value));
    }
}
