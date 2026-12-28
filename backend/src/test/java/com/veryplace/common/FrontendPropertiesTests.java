package com.veryplace.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FrontendPropertiesTests {

    @Test
    void createsAnAddressForAPage() {
        assertThat(new FrontendProperties("https://example.com").addressOf("/login"))
                .isEqualTo("https://example.com/login");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "example.com", "ftp://example.com", "https://", "https://example.com/", "https://a b"})
    void refusesAWrongAddress(String address) {
        assertThatThrownBy(() -> new FrontendProperties(address))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("FRONTEND_ADDRESS");
    }
}
