package dev.oreui.arch;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import dev.oreui.adapter262.fixture.AdapterInternalLeak;
import dev.oreui.components.fixture.BareFloatWidget;
import dev.oreui.components.fixture.ComponentsInternalLeak;
import dev.oreui.components.internal.InternalLeakTarget;
import dev.oreui.consumertest.ConsumerComponentLeak;
import dev.oreui.consumertest.ConsumerLeak;
import dev.oreui.consumertest.ConsumerRenderLeak;
import dev.oreui.consumertest.ConsumerSmoke;
import dev.oreui.core.fixture.CoreAwtLeak;
import dev.oreui.core.fixture.SystemTimeLeak;
import dev.oreui.layout.LayoutModule;
import dev.oreui.layout.fixture.LayoutMcLeak;
import dev.oreui.theme.fixture.ThemeLayoutLeak;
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