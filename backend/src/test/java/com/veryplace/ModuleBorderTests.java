package com.veryplace;

import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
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

    // Spring Modulith checks the borders between modules, but not between the packages inside one module.
    @Test
    void packagesInsideAModuleDoNotDependOnEachOtherInACircle() {
        var classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.veryplace");

        slices().matching("com.veryplace.(*).internal.(*)..")
                .should()
                .beFreeOfCycles()
                .check(classes);
    }
}
