package com.veryplace.admin.internal.overview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LogsPropertiesTests {

    @ParameterizedTest
    @ValueSource(strings = {"", "https://logs.example.com/app?team=1", "http://localhost:9000"})
    void acceptsAWebsiteOrNothing(String address) {
        assertThat(new LogsProperties(address).logsAddress()).isEqualTo(address);
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "logs.example.com", "https://", "https://a b"})
    void refusesEverythingElse(String address) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LogsProperties(address))
                .withMessageContaining("ADMIN_LOGS_ADDRESS");
    }
}
