package dev.oreui.adapter262;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Adapter-local boundaries (P26-1). The root guard cannot see this module because Loom products are
 * absent from the root test classpath.
 */
@AnalyzeClasses(packages = "dev.oreui.adapter262",
        importOptions = ImportOption.DoNotIncludeTests.class)
class AdapterBoundaryTest {
    @ArchTest
    static final ArchRule adapterMustNotUseComponentsInternal = noClasses()
            .that().resideInAPackage("dev.oreui.adapter262..")
            .should().dependOnClassesThat().resideInAPackage("dev.oreui.components.internal..");

    @ArchTest
    static final ArchRule adapterDoesNotDependOnTestmod = noClasses()
            .that().resideInAPackage("dev.oreui.adapter262..")
            .should().dependOnClassesThat().resideInAPackage("dev.oreui.testmod..");

    @ArchTest
    static final ArchRule adapterDoesNotDependOnOtherAdapters = noClasses()
            .that().resideInAPackage("dev.oreui.adapter262..")
            .should().dependOnClassesThat().resideInAnyPackage("dev.oreui.adapter263..", "dev.oreui.adapter264..");
}