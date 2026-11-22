package dev.oreui.testmod;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * testmod boundary (P26-1): the demo layer consumes public API only and never reaches into
 * {@code components.internal}.
 */
@AnalyzeClasses(packages = "dev.oreui.testmod",
        importOptions = ImportOption.DoNotIncludeTests.class)
class TestmodBoundaryTest {
    @ArchTest
    static final ArchRule testmodMustNotUseComponentsInternal = noClasses()
            .that().resideInAPackage("dev.oreui.testmod..")
            .should().dependOnClassesThat().resideInAPackage("dev.oreui.components.internal..");
}