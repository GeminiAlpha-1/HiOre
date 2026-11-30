package dev.hiore.components;

import java.util.Arrays;
import java.util.Set;

/**
 * Single-colour bitmap with a variable grid (P28). Supported grids are exactly 8, 16 and 32; the
 * 8×8 path stays the default so built-in icons and existing call sites are unchanged.
 */
public record IconSpec(int grid, int[] rows) {
    public static final int GRID = 8;
    public static final int GRID_MD = 16;
    public static final int GRID_LG = 32;
    public static final Set<Integer> SUPPORTED_GRIDS = Set.of(GRID, GRID_MD, GRID_LG);

    public IconSpec {
        if (!SUPPORTED_GRIDS.contains(grid)) {
            throw new IllegalArgumentException("icon grid must be one of 8/16/32: " + grid);
        }
        if (rows == null || rows.length != grid) {
            throw new IllegalArgumentException("icon must have exactly " + grid + " rows");
        }
        rows = rows.clone();
        int mask = grid == GRID_LG ? -1 : (1 << grid) - 1;
        for (int row : rows) {
            if ((row & ~mask) != 0) {
                throw new IllegalArgumentException("icon row must fit in " + grid + " bits: " + row);
            }
        }
    }

    public static IconSpec of(int... rows) {
        return new IconSpec(GRID, rows);
    }

    public static IconSpec ofGrid(int grid, int... rows) {
        return new IconSpec(grid, rows);
    }

    /**
     * Parses rows of {@code #}/{@code 1}/{@code X} and {@code .}/{@code 0}/space; the grid size is
     * inferred from the row count (8, 16 or 32).
     */
    public static IconSpec ofStrings(String... rows) {
        if (rows == null || !SUPPORTED_GRIDS.contains(rows.length)) {
            throw new IllegalArgumentException("icon must have 8, 16 or 32 rows");
        }
        int grid = rows.length;
        int[] bits = new int[grid];
        for (int row = 0; row < grid; row++) {
            String line = rows[row];
            if (line == null || line.length() != grid) {
                throw new IllegalArgumentException("icon row " + row + " must have " + grid + " characters");
            }
            for (int col = 0; col < grid; col++) {
                char ch = line.charAt(col);
                if (ch == '#' || ch == '1' || ch == 'X') {
                    bits[row] |= 1 << (grid - 1 - col);
                } else if (ch != '.' && ch != '0' && ch != ' ') {
                    throw new IllegalArgumentException("unexpected icon character: " + ch);
                }
            }
        }
        return new IconSpec(grid, bits);
    }

    public int row(int index) {
        return rows[index];
    }

    @Override
    public int[] rows() {
        return rows.clone();
    }

    /**
     * Number of horizontal runs of set pixels. Rendering submits one rect per run, so this is the
     * exact primitive budget for 16/32 grids (P28).
     */
    public int runCount() {
        int runs = 0;
        for (int row : rows) {
            int previous = 0;
            for (int col = 0; col < grid; col++) {
                int bit = (row >> (grid - 1 - col)) & 1;
                if (bit == 1 && previous == 0) {
                    runs++;
                }
                previous = bit;
            }
        }
        return runs;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof IconSpec spec
                && grid == spec.grid
                && Arrays.equals(rows, spec.rows);
    }

    @Override
    public int hashCode() {
        return 31 * grid + Arrays.hashCode(rows);
    }

    @Override
    public String toString() {
        return "IconSpec[" + grid + "]" + Arrays.toString(rows);
    }
}