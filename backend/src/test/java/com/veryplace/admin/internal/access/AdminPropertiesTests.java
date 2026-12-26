package com.veryplace.admin.internal.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AdminPropertiesTests {

    private static final String KEY = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";

    @ParameterizedTest
    @CsvSource({"admin@example.com, ''", "'', " + KEY, "'', ''"})
    void isOffWhenSomethingIsMissing(String email, String key) {
        assertThat(new AdminProperties(email, key).isOn()).isFalse();
    }

    @Test
    void acceptsAKeyInGroupsOfSmallLetters() {
        var settings = new AdminProperties("admin@example.com", "gezd gnbv gy3t qojq gezd gnbv gy3t qojq");

        assertThat(settings.isOn()).isTrue();
        assertThat(settings.codeKey()).isEqualTo(KEY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"GEZDGNBVGY3TQOJQ", KEY + "1", KEY + "="})
    void refusesAKeyThatIsShortOrHasWrongLettersWithoutShowingIt(String key) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new AdminProperties("admin@example.com", key))
                .withMessageContaining("ADMIN_CODE_KEY")
                .withMessageNotContaining(key);
    }

    @Test
    void neverShowsTheSettingsInTheLogs() {
        assertThat(new AdminProperties("admin@example.com", KEY).toString()).isEqualTo("AdminProperties[isOn=true]");
    }
}
