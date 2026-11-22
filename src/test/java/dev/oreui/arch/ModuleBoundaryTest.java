package dev.oreui.arch;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaConstructor;
import com.tngtech.archunit.core.domain.JavaParameter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.constructors;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Module-boundary guards for the pure-Java modules. The adapter and testmod carry their own guard
 * tests because Loom products are not on the root test classpath (P26-1).
 */
@AnalyzeClasses(packages = "dev.oreui",
        importOptions = {ImportOption.DoNotIncludeTests.class, ModuleBoundaryTest.ExcludeTestFixtures.class})
class ModuleBoundaryTest {
    private static final String RENDER_CONTEXT = "dev.oreui.components.platform.IRenderContext";
    private static final DescribedPredicate<JavaClass> IS_RENDER_CONTEXT =
            DescribedPredicate.describe(RENDER_CONTEXT, clazz -> RENDER_CONTEXT.equals(clazz.getFullName()));
    private static final DescribedPredicate<JavaClass> COMPONENTS_OUTSIDE_SCENE =
            DescribedPredicate.describe("components outside scene/layout and safe bases", clazz -> {
                String pkg = clazz.getPackageName();
                String name = clazz.getFullName();
                boolean safeBase = name.equals("dev.oreui.components.OreWidget")
                        || name.equals("dev.oreui.components.ComponentContext");
                if (safeBase) {
                    return false;
                }
                boolean inComponents = pkg.equals("dev.oreui.components")
                        || pkg.startsWith("dev.oreui.components.");
                boolean allowedPackage = pkg.startsWith("dev.oreui.components.scene")
                        || pkg.startsWith("dev.oreui.components.layout");
                return inComponents && !allowedPackage;
            });

    @ArchTest
    static final ArchRule coreIsPure = noClasses()
            .that().resideInAnyPackage("dev.oreui.core..", "dev.oreui.api..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "net.minecraft..", "com.mojang..", "net.fabricmc..",
                    "java.awt..", "javax.swing..");

    @ArchTest
    static final ArchRule coreDoesNotDependOnHigherLayers = noClasses()
            .that().resideInAnyPackage("dev.oreui.core..", "dev.oreui.api..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "dev.oreui.layout..", "dev.oreui.theme..",
                    "dev.oreui.components..", "dev.oreui.adapter262..");

    @ArchTest
    static final ArchRule layoutIsGameFree = noClasses()
            .that().resideInAPackage("dev.oreui.layout..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "net.minecraft..", "com.mojang..", "net.fabricmc..");

    @ArchTest
    static final ArchRule layoutDoesNotDependOnHigherLayers = noClasses()
            .that().resideInAPackage("dev.oreui.layout..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "dev.oreui.theme..", "dev.oreui.components..", "dev.oreui.adapter262..");

    @ArchTest
    static final ArchRule themeIsGameFree = noClasses()
            .that().resideInAPackage("dev.oreui.theme..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "net.minecraft..", "com.mojang..", "net.fabricmc..", "dev.oreui.layout..");

    @ArchTest
    static final ArchRule themeDoesNotDependOnHigherLayers = noClasses()
            .that().resideInAPackage("dev.oreui.theme..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "dev.oreui.components..", "dev.oreui.adapter262..");

    @ArchTest
    static final ArchRule componentsAreGameFree = noClasses()
            .that().resideInAPackage("dev.oreui.components..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "net.minecraft..", "com.mojang..", "net.fabricmc..", "dev.oreui.adapter262..");

    @ArchTest
    static final ArchRule internalApiIsPackagePrivate = noClasses()
            .that().resideOutsideOfPackage("dev.oreui.components.internal..")
            .and().resideInAnyPackage("dev.oreui.core..", "dev.oreui.layout..", "dev.oreui.theme..",
                    "dev.oreui.components..", "dev.oreui.api..")
            .should().dependOnClassesThat().resideInAPackage("dev.oreui.components.internal..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule consumerUsesOnlyPublicApi = noClasses()
            .that().resideInAPackage("dev.oreui.consumertest..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "dev.oreui.core..", "dev.oreui.layout..", "dev.oreui.theme..",
                    "dev.oreui.adapter262..", "dev.oreui.testmod..");

    @ArchTest
    static final ArchRule consumerReachesComponentsOnlyThroughScene = noClasses()
            .that().resideInAPackage("dev.oreui.consumertest..")
            .should().dependOnClassesThat(COMPONENTS_OUTSIDE_SCENE)
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule apiAndConsumerMustNotTouchRenderContext = noClasses()
            .that().resideInAnyPackage("dev.oreui.api..", "dev.oreui.consumertest..")
            .should().dependOnClassesThat(IS_RENDER_CONTEXT)
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule sceneModelMustNotTouchRenderContext = noClasses()
            .that().resideInAPackage("dev.oreui.components.scene..")
            .should().dependOnClassesThat(IS_RENDER_CONTEXT)
            .allowEmptyShould(true);

    /**
     * P26-6: public widget constructors take tokens, not bare float dimensions. Numeric state
     * (slider value, virtual row height) and layout-internal geometry are exempt.
     */
    @ArchTest
    static final ArchRule publicConstructorsAvoidBareFloatDimensions = constructors()
            .that().arePublic()
            .and().areDeclaredInClassesThat().resideInAPackage("dev.oreui.components..")
            .and().areDeclaredInClassesThat().resideOutsideOfPackage("dev.oreui.components.platform..")
            .and().areDeclaredInClassesThat()
            .doNotHaveFullyQualifiedName("dev.oreui.components.OreVirtualList")
            .should(new ArchCondition<JavaConstructor>("avoid bare float size parameters") {
                @Override
                public void check(JavaConstructor constructor, ConditionEvents events) {
                    for (JavaParameter parameter : constructor.getParameters()) {
                        if (parameter.getRawType().isPrimitive()
                                && "float".equals(parameter.getRawType().getName())) {
                            events.add(SimpleConditionEvent.violated(constructor,
                                    constructor.getFullName() + " takes bare float parameter #"
                                            + parameter.getIndex()));
                        }
                    }
                }
            });

    /**
     * P30-14: time must come from {@code ITimeSource}; pure-Java production code may not read the
     * system clock directly. The adapter owns the platform clock implementation.
     */
    @ArchTest
    static final ArchRule noSystemNanoTime = noClasses()
            .that().resideInAnyPackage("dev.oreui.core..", "dev.oreui.layout..",
                    "dev.oreui.theme..", "dev.oreui.components..", "dev.oreui.api..",
                    "dev.oreui.consumertest..")
            .should().callMethod(System.class, "nanoTime");

    @ArchTest
    static final ArchRule noSystemCurrentTimeMillis = noClasses()
            .that().resideInAnyPackage("dev.oreui.core..", "dev.oreui.layout..",
                    "dev.oreui.theme..", "dev.oreui.components..", "dev.oreui.api..",
                    "dev.oreui.consumertest..")
            .should().callMethod(System.class, "currentTimeMillis");

    /**
     * Mirrors the adapter-local guard; the rule stays empty here because adapter classes are not on
     * the root test classpath. {@link ArchRuleNegativeTest} proves it rejects a violation.
     */
    @ArchTest
    static final ArchRule adapterMustNotUseComponentsInternal = noClasses()
            .that().resideInAPackage("dev.oreui.adapter262..")
            .should().dependOnClassesThat().resideInAPackage("dev.oreui.components.internal..")
            .allowEmptyShould(true);

    public static final class ExcludeTestFixtures implements ImportOption {
        @Override
        public boolean includes(Location location) {
            return !location.contains("build/classes/java/test")
                    && !location.contains("/test-classes/")
                    && !location.contains("fixture");
        }
    }
}