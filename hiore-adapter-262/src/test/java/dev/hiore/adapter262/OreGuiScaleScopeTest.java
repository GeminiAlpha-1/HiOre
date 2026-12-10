package dev.hiore.adapter262;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OreGuiScaleScopeTest {
    @Test
    void scopesOverrideAndRestorePerThreadWithNesting() {
        try {
            assertEquals(OreGuiScale.SYNC, OreGuiScale.scope());

            int outer = OreGuiScale.pushScope(2);
            assertEquals(2, OreGuiScale.scope());

            // Input dispatch happens inside a render pass; popping the inner scope must restore
            // the outer screen scale instead of clearing it (issue 3).
            int inner = OreGuiScale.pushScope(3);
            assertEquals(3, OreGuiScale.scope());
            OreGuiScale.popScope(inner);
            assertEquals(2, OreGuiScale.scope());

            int sync = OreGuiScale.pushScope(OreGuiScale.SYNC);
            assertEquals(OreGuiScale.SYNC, OreGuiScale.scope());
            OreGuiScale.popScope(sync);
            assertEquals(2, OreGuiScale.scope());

            OreGuiScale.popScope(outer);
            assertEquals(OreGuiScale.SYNC, OreGuiScale.scope());
        } finally {
            OreGuiScale.popScope(OreGuiScale.SYNC);
        }
    }
}