package dev.hiore.components.layout;

import dev.hiore.components.OreWidget;
import dev.hiore.theme.SizeToken;

/**
 * One column: either a fixed token width or a positive flex weight (P27). Percent/media queries are
 * intentionally unsupported.
 */
public record ColumnSpec(OreWidget content, int weight, SizeToken fixedWidth) {
    public ColumnSpec {
        if (fixedWidth == null && weight < 1) {
            throw new IllegalArgumentException("weight must be >= 1 when fixedWidth is null");
        }
        if (fixedWidth != null && weight != 0) {
            throw new IllegalArgumentException("fixed-width columns must use weight 0");
        }
    }

    public static ColumnSpec flex(OreWidget content, int weight) {
        return new ColumnSpec(content, weight, null);
    }

    public static ColumnSpec fixed(OreWidget content, SizeToken width) {
        return new ColumnSpec(content, 0, width);
    }
}