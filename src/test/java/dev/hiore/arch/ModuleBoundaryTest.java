package dev.hiore.arch;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaConstructor;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaParameter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.constructors;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Module-boundary guards for the pure-Java modules. The adapter and testmod carry their own guard
 * tests because Loom products are not on the root test classpath (P26-1).
 */
@AnalyzeClasses(packages = "dev.hiore",
        importOptions = {ImportOption.DoNotIncludeTests.class, ModuleBoundaryTest.ExcludeTestFixtures.class})
class ModuleBoundaryTest {
    private static final String RENDER_CONTEXT = "dev.hiore.components.platform.IRenderContext";
    private static final DescribedPredicate<JavaClass> IS_RENDER_CONTEXT =
            DescribedPredicate.describe(RENDER_CONTEXT, clazz -> RENDER_CONTEXT.equals(clazz.getFullName()));
    private static final DescribedPredicate<JavaClass> COMPONENTS_OUTSIDE_SCENE =
            DescribedPredicate.describe("components outside scene/layout and safe bases", clazz -> {
                String pkg = clazz.getPackageName();
                String name = clazz.getFullName();
                boolean safeBase = name.equals("dev.hiore.components.OreWidget")
                        || name.equals("dev.hiore.components.ComponentContext");
                if (safeBase) {
                    return false;
                }
                boolean inComponents = pkg.equals("dev.hiore.components")
                        || pkg.startsWith("dev.hiore.components.");
                boolean allowedPackage = pkg.startsWith("dev.hiore.components.scene")
                        || pkg.startsWith("dev.hiore.components.layout");
                return inComponents && !allowedPackage;
            });

    @ArchTest
    static final ArchRule coreIsPure = noClasses()
            .that().resideInAnyPackage("dev.hiore.core..", "dev.hiore.api..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "net.minecraft..", "com.mojang..", "net.fabricmc..",
                    "java.awt..", "javax.swing..");

    @ArchTest
    static final ArchRule coreDoesNotDependOnHigherLayers = noClasses()
            .that().resideInAnyPackage("dev.hiore.core..", "dev.hiore.api..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "dev.hiore.layout..", "dev.hiore.theme..",
                    "dev.hiore.components..", "dev.hiore.adapter262..");

    @ArchTest
    static final ArchRule layoutIsGameFree = noClasses()
            .that().resideInAPackage("dev.hiore.layout..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "net.minecraft..", "com.mojang..", "net.fabricmc..");

    @ArchTest
    static final ArchRule layoutDoesNotDependOnHigherLayers = noClasses()
            .that().resideInAPackage("dev.hiore.layout..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "dev.hiore.theme..", "dev.hiore.components..", "dev.hiore.adapter262..");

    @ArchTest
    static final ArchRule themeIsGameFree = noClasses()
            .that().resideInAPackage("dev.hiore.theme..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "net.minecraft..", "com.mojang..", "net.fabricmc..", "dev.hiore.layout..");

    @ArchTest
    static final ArchRule themeDoesNotDependOnHigherLayers = noClasses()
            .that().resideInAPackage("dev.hiore.theme..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "dev.hiore.components..", "dev.hiore.adapter262..");

    @ArchTest
    static final ArchRule componentsAreGameFree = noClasses()
            .that().resideInAPackage("dev.hiore.components..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "net.minecraft..", "com.mojang..", "net.fabricmc..", "dev.hiore.adapter262..");

    @ArchTest
    static final ArchRule internalApiIsPackagePrivate = noClasses()
            .that().resideOutsideOfPackage("dev.hiore.components.internal..")
            .and().resideInAnyPackage("dev.hiore.core..", "dev.hiore.layout..", "dev.hiore.theme..",
                    "dev.hiore.components..", "dev.hiore.api..")
            .should().dependOnClassesThat().resideInAPackage("dev.hiore.components.internal..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule consumerUsesOnlyPublicApi = noClasses()
            .that().resideInAPackage("dev.hiore.consumertest..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "dev.hiore.core..", "dev.hiore.layout..", "dev.hiore.theme..",
                    "dev.hiore.adapter262..", "dev.hiore.testmod..");

    @ArchTest
    static final ArchRule consumerReachesComponentsOnlyThroughScene = noClasses()
            .that().resideInAPackage("dev.hiore.consumertest..")
            .should().dependOnClassesThat(COMPONENTS_OUTSIDE_SCENE)
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule apiAndConsumerMustNotTouchRenderContext = noClasses()
            .that().resideInAnyPackage("dev.hiore.api..", "dev.hiore.consumertest..")
            .should().dependOnClassesThat(IS_RENDER_CONTEXT)
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule sceneModelMustNotTouchRenderContext = noClasses()
            .that().resideInAPackage("dev.hiore.components.scene..")
            .should().dependOnClassesThat(IS_RENDER_CONTEXT)
            .allowEmptyShould(true);

    // Pin the owner, name and JVM descriptor, including return type. A new overload needs review.
    private static final Set<String> LEGACY = legacySignatures();

    private static Set<String> legacySignatures() {
        try (var input = ModuleBoundaryTest.class.getResourceAsStream("/legacy-scene-signatures.txt")) {
            if (input == null) {
                throw new IllegalStateException("Missing scene API baseline");
            }
            try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.toUnmodifiableSet());
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String signature(JavaCodeUnit unit) {
        String prefix = unit.getModifiers().contains(JavaModifier.STATIC) ? "static " : "";
        return prefix + unit.getOwner().getName() + "." + unit.getName() + unit.getDescriptor();
    }

    @ArchTest
    static void legacySceneApiRemainsCallable(JavaClasses imported) {
        Set<String> missing = new HashSet<>(LEGACY);
        for (JavaClass type : imported) {
            if (!type.getModifiers().contains(JavaModifier.PUBLIC)) {
                continue;
            }
            for (JavaCodeUnit unit : type.getCodeUnits()) {
                if (unit.getModifiers().contains(JavaModifier.PUBLIC)) {
                    missing.remove(signature(unit));
                }
            }
        }
        if (!missing.isEmpty()) {
            throw new AssertionError("Missing public scene signatures: " + missing);
        }
    }

    @ArchTest
    static final ArchRule sceneAndIconTokens = classes()
            .that().resideInAPackage("dev.hiore.components..")
            .and(DescribedPredicate.describe("scene builders and icon buttons",
                    type -> type.getSimpleName().equals("SceneBuilder")
                            || type.getSimpleName().equals("OreIconButton")))
            .should(new ArchCondition<JavaClass>("review numeric and resource parameters") {
                @Override
                public void check(JavaClass type, ConditionEvents events) {
                    for (JavaCodeUnit unit : type.getCodeUnits()) {
                        if (!unit.getModifiers().contains(JavaModifier.PUBLIC)
                                || unit.getModifiers().contains(JavaModifier.BRIDGE)
                                || LEGACY.contains(signature(unit))) {
                            continue;
                        }
                        for (JavaParameter parameter : unit.getParameters()) {
                            JavaClass raw = parameter.getRawType();
                            while (raw.isArray()) {
                                raw = raw.getComponentType();
                            }
                            if (raw.isEquivalentTo(String.class)
                                    || raw.isPrimitive() && !raw.isEquivalentTo(boolean.class)
                                    || raw.isAssignableTo(Number.class)) {
                                events.add(SimpleConditionEvent.violated(unit, unit.getFullName()
                                        + " unreviewed raw parameter #" + parameter.getIndex()));
                            }
                        }
                    }
                }
            });

    /**
     * P26-6: public widget constructors take tokens, not bare float dimensions. Numeric state
     * (slider value, virtual row height) and layout-internal geometry are exempt.
     */
    @ArchTest
    static final ArchRule publicConstructorsAvoidBareFloatDimensions = constructors()
            .that().arePublic()
            .and().areDeclaredInClassesThat().resideInAPackage("dev.hiore.components..")
            .and().areDeclaredInClassesThat().resideOutsideOfPackage("dev.hiore.components.platform..")
            .should(new ArchCondition<JavaConstructor>("avoid bare float size parameters") {
                @Override
                public void check(JavaConstructor constructor, ConditionEvents events) {
                    if (LEGACY.contains(signature(constructor))) {
                        return;
                    }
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
            .that().resideInAnyPackage("dev.hiore.core..", "dev.hiore.layout..",
                    "dev.hiore.theme..", "dev.hiore.components..", "dev.hiore.api..",
                    "dev.hiore.consumertest..")
            .should().callMethod(System.class, "nanoTime");

    @ArchTest
    static final ArchRule noSystemCurrentTimeMillis = noClasses()
            .that().resideInAnyPackage("dev.hiore.core..", "dev.hiore.layout..",
                    "dev.hiore.theme..", "dev.hiore.components..", "dev.hiore.api..",
                    "dev.hiore.consumertest..")
            .should().callMethod(System.class, "currentTimeMillis");

    /**
     * Mirrors the adapter-local guard; the rule stays empty here because adapter classes are not on
     * the root test classpath. {@link ArchRuleNegativeTest} proves it rejects a violation.
     */
    @ArchTest
    static final ArchRule adapterMustNotUseComponentsInternal = noClasses()
            .that().resideInAPackage("dev.hiore.adapter262..")
            .should().dependOnClassesThat().resideInAPackage("dev.hiore.components.internal..")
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