package com.veryplace.admin.internal.access;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AuthenticatorCodesTests {

    private static final Instant NOW = Instant.ofEpochSecond(1_111_111_111);
    private static final String CODE = "050471";

    /** The key of the examples in RFC 6238, "12345678901234567890". */
    private final AuthenticatorCodes codes = new AuthenticatorCodes("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ");

    /** The examples of the standard, so every authenticator app shows the same codes. */
    @ParameterizedTest
    @CsvSource({
        "59, 287082",
        "1111111109, 081804",
        "1111111111, 050471",
        "1234567890, 005924",
        "2000000000, 279037",
        "20000000000, 353130"
    })
    void acceptsTheCodesOfTheStandard(long second, String code) {
        assertThat(codes.findNumber(code, Instant.ofEpochSecond(second))).hasValue(second / 30);
    }

    @Test
    void acceptsTheCodeBeforeAndAfterButNoOther() {
        assertThat(codes.findNumber(CODE, NOW.minusSeconds(30))).isPresent();
        assertThat(codes.findNumber(CODE, NOW.plusSeconds(30))).isPresent();

        assertThat(codes.findNumber(CODE, NOW.minusSeconds(60))).isEmpty();
        assertThat(codes.findNumber(CODE, NOW.plusSeconds(60))).isEmpty();
    }

    /** The number says which code it was, so it can be used only once. It must not depend on the time of the try. */
    @Test
    void oneCodeAlwaysHasTheSameNumber() {
        assertThat(codes.findNumber(CODE, NOW.plusSeconds(30))).isEqualTo(codes.findNumber(CODE, NOW));
    }

    @ParameterizedTest
    @ValueSource(strings = {"050472", "", "50471", "0504710", "०५०४७१"})
    void refusesEverythingElse(String code) {
        assertThat(codes.findNumber(code, NOW)).isEmpty();
    }
}
