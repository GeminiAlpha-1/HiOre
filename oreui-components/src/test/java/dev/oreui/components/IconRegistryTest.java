package dev.oreui.components;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IconRegistryTest {
    @Test
    void builtInIconsResolve() {
        for (IconKey key : OreIcons.all()) {
            assertTrue(IconRegistry.isRegistered(key), key.id());
            assertNotNull(IconRegistry.get(key), key.id());
        }
    }

    @Test
    void customBitmapCanBeRegisteredAndParsed() {
        IconKey key = IconKey.of("test:custom-arrow");
        IconSpec spec = IconSpec.ofStrings(
                "........",
                "...##...",
                "..####..",
                ".######.",
                "..####..",
                "...##...",
                "........",
                "........");

        IconRegistry.register(key, spec);

        assertTrue(IconRegistry.isRegistered(key));
        assertEquals(0b00011000, IconRegistry.require(key).row(1));
        assertArrayEquals(new int[] {0, 24, 60, 126, 60, 24, 0, 0}, IconRegistry.require(key).rows());
    }

    @Test
    void duplicateRegistrationWithDifferentBitmapIsRejected() {
        IconKey key = IconKey.of("test:duplicate");
        IconRegistry.register(key, IconSpec.of(
                0, 0, 0, 0, 0, 0, 0, 0));

        assertThrows(IllegalArgumentException.class, () -> IconRegistry.register(key, IconSpec.of(
                1, 1, 1, 1, 1, 1, 1, 1)));
    }

    @Test
    void missingIconReturnsPlaceholderWithoutThrowing() {
        IconSpec spec = IconRegistry.require(IconKey.of("test:missing"));
        assertNotNull(spec);
        assertEquals(8, spec.rows().length);
    }

    @Test
    void invalidBitmapShapesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> IconSpec.of(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> IconSpec.ofStrings("........"));
        assertThrows(IllegalArgumentException.class, () -> IconSpec.ofStrings(
                ".......", "........", "........", "........",
                "........", "........", "........", "........"));
        assertThrows(IllegalArgumentException.class, () -> IconSpec.of(0, 0, 0, 0, 0, 0, 0, 0x100));
        assertFalse(IconRegistry.isRegistered(IconKey.of("test:never-registered")));
    }

    @Test
    void parsesSixteenAndThirtyTwoGrids() {
        int[] rows16 = new int[16];
        java.util.Arrays.fill(rows16, 0xFFFF);
        IconSpec sixteen = IconSpec.ofGrid(16, rows16);
        assertEquals(16, sixteen.grid());
        assertEquals(16, sixteen.rows().length);

        int[] rows32 = new int[32];
        java.util.Arrays.fill(rows32, -1);
        IconSpec thirtyTwo = IconSpec.ofGrid(32, rows32);
        assertEquals(32, thirtyTwo.grid());
        assertEquals(32, thirtyTwo.runCount());
    }

    @Test
    void ofStringsInfersGridFromRowCount() {
        String[] rows = new String[16];
        java.util.Arrays.fill(rows, "................");
        IconSpec spec = IconSpec.ofStrings(rows);
        assertEquals(16, spec.grid());
        assertEquals(0, spec.runCount());
    }

    @Test
    void rejectsUnsupportedGridAndWrongRowCount() {
        assertThrows(IllegalArgumentException.class, () -> IconSpec.ofGrid(12, new int[12]));
        assertThrows(IllegalArgumentException.class, () -> IconSpec.ofGrid(16, 0, 0));
    }

    @Test
    void runCountCountsHorizontalRuns() {
        IconSpec spec = IconSpec.of(0b10101010, 0, 0, 0, 0, 0, 0, 0);
        assertEquals(4, spec.runCount());
    }
}