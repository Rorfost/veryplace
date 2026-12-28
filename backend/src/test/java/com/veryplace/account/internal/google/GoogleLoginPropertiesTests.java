package com.veryplace.account.internal.google;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class GoogleLoginPropertiesTests {

    @Test
    void isOnOnlyWithBothKeys() {
        assertThat(settings("id", "secret").isOn()).isTrue();
        assertThat(settings("", "").isOn()).isFalse();
        assertThat(settings(" ", " ").isOn()).isFalse();
    }

    @Test
    void refusesHalfOfTheKeys() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> settings("id", ""))
                .withMessageContaining("GOOGLE_CLIENT_SECRET");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> settings("", "my-secret"))
                .withMessageContaining("GOOGLE_CLIENT_ID")
                .withMessageNotContaining("my-secret");
    }

    @Test
    void hidesTheSecret() {
        assertThat(settings("id", "my-secret")).asString().doesNotContain("my-secret");
    }

    private static GoogleLoginProperties settings(String clientId, String clientSecret) {
        return new GoogleLoginProperties(clientId, clientSecret, "login", "token", "keys", "photos");
    }
}
