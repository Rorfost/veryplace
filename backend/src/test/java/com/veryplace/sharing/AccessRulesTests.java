package com.veryplace.sharing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AccessRulesTests {

    @Test
    void neverPrintsThePassword() {
        var rules = new AccessRules(null, "blue river", 3);

        assertThat(rules.toString()).contains("maxOpens=3").doesNotContain("blue river");
    }
}
