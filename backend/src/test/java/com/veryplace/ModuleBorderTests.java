package com.veryplace;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModuleBorderTests {

    private final ApplicationModules modules = ApplicationModules.of(VeryplaceApplication.class);

    @Test
    void modulesRespectTheirBorders() {
        modules.verify();
    }

    // Without this, the border check would also pass when no modules are found.
    @Test
    void findsTheAccountModule() {
        assertThat(modules.getModuleByName("account")).isPresent();
    }
}
