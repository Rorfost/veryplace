package com.veryplace.common.internal.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FrontendSecretPropertiesTests {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    void isOffWithoutASecret() {
        assertThat(new FrontendSecretProperties("").isOn()).isFalse();
        assertThat(new FrontendSecretProperties(SECRET).isOn()).isTrue();
    }

    // The last one is what a host sends when it does not find its own setting.
    @ParameterizedTest
    @ValueSource(strings = {"too-short", "0123456789abcdef 0123456789abcdef", "$FRONTEND_SECRET"})
    void refusesASecretThatIsEasyToGuessOrDoesNotFitIntoAHeader(String secret) {
        assertThatThrownBy(() -> new FrontendSecretProperties(secret))
                .hasMessageContaining("FRONTEND_SECRET")
                .hasMessageNotContaining(secret);
    }

    @Test
    void neverPrintsTheSecret() {
        assertThat(new FrontendSecretProperties(SECRET)).hasToString("FrontendSecretProperties[isOn=true]");
    }
}
