package dev.oreui.adapter262;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScreenHookBindingTest {
    @Test
    void bindsTickAndRemoveOnce() {
        ScreenHookBinding binding = new ScreenHookBinding();
        int[] tickBinds = {0};
        int[] removeBinds = {0};

        binding.bind(() -> tickBinds[0]++, () -> removeBinds[0]++);
        binding.bind(() -> tickBinds[0]++, () -> removeBinds[0]++);

        assertTrue(binding.isBound());
        assertEquals(1, tickBinds[0]);
        assertEquals(1, removeBinds[0]);
    }

    @Test
    void invalidateAllowsTickAndRemoveToRebind() {
        ScreenHookBinding binding = new ScreenHookBinding();
        int[] tickBinds = {0};
        int[] removeBinds = {0};

        binding.bind(() -> tickBinds[0]++, () -> removeBinds[0]++);
        binding.invalidate();
        assertFalse(binding.isBound());

        binding.bind(() -> tickBinds[0]++, () -> removeBinds[0]++);

        assertTrue(binding.isBound());
        assertEquals(2, tickBinds[0]);
        assertEquals(2, removeBinds[0]);
    }
}