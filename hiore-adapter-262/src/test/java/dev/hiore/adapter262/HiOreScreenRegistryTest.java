package dev.hiore.adapter262;

import dev.hiore.components.LiteralText;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** E6: HiOreScreenRegistry ordering, availability filter, last-opened and exception isolation. */
class HiOreScreenRegistryTest {
    private static HiOreScreenRegistry.Entry entry(String id, int priority, boolean available,
                                                   AtomicInteger opened) {
        return new HiOreScreenRegistry.Entry(id, new LiteralText(id), null, null, priority,
                () -> available, opened::incrementAndGet);
    }

    @Test
    void entriesAreSortedByPriorityThenId() {
        AtomicInteger opened = new AtomicInteger();
        HiOreScreenRegistry.register(entry("t:b", 5, true, opened));
        HiOreScreenRegistry.register(entry("t:a", 5, true, opened));
        HiOreScreenRegistry.register(entry("t:c", 1, true, opened));
        try {
            List<String> ids = HiOreScreenRegistry.entries().stream()
                    .map(HiOreScreenRegistry.Entry::id).filter(id -> id.startsWith("t:")).toList();
            assertEquals(List.of("t:c", "t:a", "t:b"), ids);
        } finally {
            HiOreScreenRegistry.unregister("t:a");
            HiOreScreenRegistry.unregister("t:b");
            HiOreScreenRegistry.unregister("t:c");
        }
    }

    @Test
    void availableEntriesFiltersUnavailable() {
        AtomicInteger opened = new AtomicInteger();
        HiOreScreenRegistry.register(entry("av:yes", 0, true, opened));
        HiOreScreenRegistry.register(entry("av:no", 0, false, opened));
        try {
            List<String> ids = HiOreScreenRegistry.availableEntries().stream()
                    .map(HiOreScreenRegistry.Entry::id).filter(id -> id.startsWith("av:")).toList();
            assertTrue(ids.contains("av:yes"));
            assertFalse(ids.contains("av:no"));
        } finally {
            HiOreScreenRegistry.unregister("av:yes");
            HiOreScreenRegistry.unregister("av:no");
        }
    }

    @Test
    void openIsolatesOpenerExceptionAndReturnsFalse() {
        HiOreScreenRegistry.register(new HiOreScreenRegistry.Entry("boom:x", new LiteralText("x"),
                null, null, 0, null, () -> {
                    throw new IllegalStateException("boom");
                }));
        try {
            assertFalse(HiOreScreenRegistry.open("boom:x"));
        } finally {
            HiOreScreenRegistry.unregister("boom:x");
        }
    }

    @Test
    void openLastOrDefaultFallsBackToFirstAvailable() {
        AtomicInteger first = new AtomicInteger();
        AtomicInteger second = new AtomicInteger();
        HiOreScreenRegistry.register(entry("old:a", 0, true, first));
        HiOreScreenRegistry.register(entry("old:b", 1, true, second));
        try {
            HiOreScreenRegistry.recordOpened("old:b");
            assertTrue(HiOreScreenRegistry.openLastOrDefault());
            assertEquals(1, second.get());
            assertEquals(0, first.get());
            assertEquals("old:b", HiOreScreenRegistry.lastOpenedId());
        } finally {
            HiOreScreenRegistry.unregister("old:a");
            HiOreScreenRegistry.unregister("old:b");
        }
    }
}