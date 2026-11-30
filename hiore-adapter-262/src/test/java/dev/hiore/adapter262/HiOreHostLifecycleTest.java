package dev.hiore.adapter262;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HiOreHostLifecycleTest {
    @Test
    void mountResizeRebindsTickAndRemove() {
        FakeHost host = new FakeHost();

        host.mount();
        assertTrue(host.lifecycle.isMounted());
        assertEquals(HostLifecycle.Phase.MOUNTED, host.lifecycle.phase());
        assertEquals(1, host.tickBindCount);
        assertEquals(1, host.removeBindCount);
        assertTrue(host.hooks.isBound());

        host.beforeInit();
        assertEquals(HostLifecycle.Phase.PENDING_REBIND, host.lifecycle.phase());
        assertFalse(host.hooks.isBound());
        assertTrue(host.afterInit());
        assertEquals(HostLifecycle.Phase.MOUNTED, host.lifecycle.phase());
        assertEquals(2, host.tickBindCount);
        assertEquals(2, host.removeBindCount);
        assertTrue(host.hooks.isBound());

        assertFalse(host.afterInit());
        assertEquals(2, host.tickBindCount);
        assertEquals(2, host.removeBindCount);

        host.unmount();
        assertFalse(host.lifecycle.isMounted());
        assertFalse(host.hooks.isBound());
        assertFalse(host.lifecycle.beforeInit());
        assertFalse(host.lifecycle.takeRebind());
    }

    @Test
    void duplicateMountReusesExistingHost() {
        HostTable<String, FakeHost> table = new HostTable<>();
        FakeHost first = new FakeHost();
        FakeHost duplicate = new FakeHost();

        assertSame(first, table.addIfAbsent("screen", first));
        assertSame(first, table.addIfAbsent("screen", duplicate));
        assertEquals(1, table.size());
        assertSame(first, table.find("screen"));
    }

    @Test
    void twoScreensKeepIndependentHosts() {
        HostTable<String, FakeHost> table = new HostTable<>();
        FakeHost left = new FakeHost();
        FakeHost right = new FakeHost();
        table.addIfAbsent("left", left);
        table.addIfAbsent("right", right);
        left.mount();
        right.mount();

        left.beforeInit();
        assertTrue(left.lifecycle.phase() == HostLifecycle.Phase.PENDING_REBIND);
        assertTrue(right.lifecycle.phase() == HostLifecycle.Phase.MOUNTED);
        assertEquals(2, table.size());
        assertSame(left, table.find("left"));
        assertSame(right, table.find("right"));
    }

    @Test
    void unmountOnlyRemovesItsOwnEntry() {
        HostTable<String, FakeHost> table = new HostTable<>();
        FakeHost host = new FakeHost();
        table.addIfAbsent("screen", host);

        assertFalse(table.remove("screen", new FakeHost()));
        assertSame(host, table.find("screen"));
        assertTrue(table.remove("screen", host));
        assertNull(table.find("screen"));
        assertEquals(0, table.size());
    }

    private static final class FakeHost {
        private final HostLifecycle lifecycle = new HostLifecycle();
        private final ScreenHookBinding hooks = new ScreenHookBinding();
        private int tickBindCount;
        private int removeBindCount;

        private void mount() {
            lifecycle.mount();
            bindHooks();
        }

        private void beforeInit() {
            if (lifecycle.beforeInit()) {
                hooks.invalidate();
            }
        }

        private boolean afterInit() {
            if (!lifecycle.takeRebind()) {
                return false;
            }
            bindHooks();
            return true;
        }

        private void unmount() {
            if (!lifecycle.isMounted()) {
                return;
            }
            lifecycle.detach();
            hooks.invalidate();
        }

        private void bindHooks() {
            hooks.bind(() -> tickBindCount++, () -> removeBindCount++);
        }
    }
}