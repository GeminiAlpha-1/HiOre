package dev.hiore.arch;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import dev.hiore.adapter262.fixture.AdapterInternalLeak;
import dev.hiore.components.fixture.BareFloatWidget;
import dev.hiore.components.fixture.SceneBuilder;
import dev.hiore.components.fixture.OreIconButton;
import dev.hiore.components.fixture.ComponentsInternalLeak;
import dev.hiore.components.internal.InternalLeakTarget;
import dev.hiore.consumertest.ConsumerComponentLeak;
import dev.hiore.consumertest.ConsumerLeak;
import dev.hiore.consumertest.ConsumerRenderLeak;
import dev.hiore.consumertest.ConsumerSmoke;
import dev.hiore.core.fixture.CoreAwtLeak;
import dev.hiore.core.fixture.SystemTimeLeak;
import dev.hiore.layout.LayoutModule;
import dev.hiore.layout.fixture.LayoutMcLeak;
import dev.hiore.theme.fixture.ThemeLayoutLeak;
import net.minecraft.client.Minecraft;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Proves that each module-boundary rule actually rejects a violation. The
 * fixtures live under src/test and are excluded from the automatic scan.
 */
class ArchRuleNegativeTest {
    private static final ClassFileImporter IMPORTER = new ClassFileImporter();

    @Test
    void coreRejectsAwtDependency() {
        JavaClasses classes = IMPORTER.importClasses(CoreAwtLeak.class);
        assertThrows(AssertionError.class, () -> ModuleBoundaryTest.coreIsPure.check(classes));
    }

    @Test
    void layoutRejectsMinecraftDependency() {
        JavaClasses classes = IMPORTER.importClasses(LayoutMcLeak.class, Minecraft.class);
        assertThrows(AssertionError.class, () -> ModuleBoundaryTest.layoutIsGameFree.check(classes));
    }

    @Test
    void themeRejectsLayoutDependency() {
        JavaClasses classes = IMPORTER.importClasses(ThemeLayoutLeak.class, LayoutModule.class);
        assertThrows(AssertionError.class, () -> ModuleBoundaryTest.themeIsGameFree.check(classes));
    }

    @Test
    void componentsRejectInternalAccess() {
        JavaClasses classes = IMPORTER.importClasses(ComponentsInternalLeak.class, InternalLeakTarget.class);
        assertThrows(AssertionError.class,
                () -> ModuleBoundaryTest.internalApiIsPackagePrivate.check(classes));
    }

    @Test
    void consumerRejectsNonApiDependency() {
        JavaClasses classes = IMPORTER.importClasses(ConsumerLeak.class, LayoutModule.class);
        assertThrows(AssertionError.class,
                () -> ModuleBoundaryTest.consumerUsesOnlyPublicApi.check(classes));
    }

    @Test
    void consumerRejectsComponentsOutsideScene() {
        JavaClasses classes = IMPORTER.importClasses(ConsumerComponentLeak.class);
        assertThrows(AssertionError.class,
                () -> ModuleBoundaryTest.consumerReachesComponentsOnlyThroughScene.check(classes));
    }

    @Test
    void apiAndConsumerRejectRenderContext() {
        JavaClasses classes = IMPORTER.importClasses(ConsumerRenderLeak.class);
        assertThrows(AssertionError.class,
                () -> ModuleBoundaryTest.apiAndConsumerMustNotTouchRenderContext.check(classes));
    }

    @Test
    void adapterRejectsInternalAccess() {
        JavaClasses classes = IMPORTER.importClasses(AdapterInternalLeak.class, InternalLeakTarget.class);
        assertThrows(AssertionError.class,
                () -> ModuleBoundaryTest.adapterMustNotUseComponentsInternal.check(classes));
    }

    @Test
    void publicWidgetConstructorsRejectBareFloat() {
        JavaClasses classes = IMPORTER.importClasses(BareFloatWidget.class);
        assertThrows(AssertionError.class,
                () -> ModuleBoundaryTest.publicConstructorsAvoidBareFloatDimensions.check(classes));
    }

    @Test
    void sceneAndIconGuardAcceptsProductionTokens() {
        var classes = IMPORTER.importClasses(dev.hiore.components.scene.SceneBuilder.class,
                dev.hiore.components.OreIconButton.class);
        assertDoesNotThrow(() -> ModuleBoundaryTest.sceneAndIconTokens.check(classes));
    }

    @Test
    void sceneAndIconGuardRejectsRawOverloadsAndResourceStrings() {
        var classes = IMPORTER.importClasses(SceneBuilder.class, OreIconButton.class);
        var violations = ModuleBoundaryTest.sceneAndIconTokens.evaluate(classes).getFailureReport().getDetails();
        org.junit.jupiter.api.Assertions.assertEquals(4, violations.size(), violations.toString());
    }

    @Test
    void incompleteApiFailsCompatibilityGuard() {
        var classes = IMPORTER.importClasses(dev.hiore.components.OreIconButton.class);
        assertThrows(AssertionError.class, () -> ModuleBoundaryTest.legacySceneApiRemainsCallable(classes));
    }

    @Test
    void coreRejectsDirectSystemClock() {
        JavaClasses classes = IMPORTER.importClasses(SystemTimeLeak.class);
        assertThrows(AssertionError.class, () -> ModuleBoundaryTest.noSystemNanoTime.check(classes));
        assertThrows(AssertionError.class,
                () -> ModuleBoundaryTest.noSystemCurrentTimeMillis.check(classes));
    }

    @Test
    void consumerSmokeUsesOnlyApi() {
        JavaClasses classes = IMPORTER.importClasses(ConsumerSmoke.class);
        assertDoesNotThrow(() -> ModuleBoundaryTest.consumerUsesOnlyPublicApi.check(classes));
        assertDoesNotThrow(() -> ModuleBoundaryTest.consumerReachesComponentsOnlyThroughScene.check(classes));
        assertDoesNotThrow(() -> ModuleBoundaryTest.apiAndConsumerMustNotTouchRenderContext.check(classes));
    }
}