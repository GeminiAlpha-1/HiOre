package dev.hiore.layout;

import dev.hiore.core.geom.Insets;

public final class LayoutStyle {
    public enum Direction {
        ROW,
        ROW_REVERSE,
        COLUMN,
        COLUMN_REVERSE
    }

    public enum Align {
        START,
        CENTER,
        END,
        STRETCH
    }

    public enum Justify {
        START,
        CENTER,
        END,
        SPACE_BETWEEN
    }

    public enum Position {
        RELATIVE,
        ABSOLUTE
    }

    public enum Wrap {
        NO_WRAP,
        WRAP
    }

    private Direction direction = Direction.ROW;
    private Align alignItems = Align.STRETCH;
    private Justify justifyContent = Justify.START;
    private Position position = Position.RELATIVE;
    private Wrap wrap = Wrap.NO_WRAP;
    private float width = Float.NaN;
    private float height = Float.NaN;
    private float minWidth;
    private float minHeight;
    private float maxWidth = Float.NaN;
    private float maxHeight = Float.NaN;
    private float rowGap;
    private float columnGap;
    private float flexGrow;
    private float flexShrink = 1f;
    private float insetLeft = Float.NaN;
    private float insetTop = Float.NaN;
    private float insetRight = Float.NaN;
    private float insetBottom = Float.NaN;
    private final Insets padding = new Insets();
    private final Insets margin = new Insets();
    private boolean dirty = true;

    public Direction direction() {
        return direction;
    }

    public LayoutStyle direction(Direction value) {
        direction = value;
        dirty = true;
        return this;
    }

    public Align alignItems() {
        return alignItems;
    }

    public LayoutStyle alignItems(Align value) {
        alignItems = value;
        dirty = true;
        return this;
    }

    public Justify justifyContent() {
        return justifyContent;
    }

    public LayoutStyle justifyContent(Justify value) {
        justifyContent = value;
        dirty = true;
        return this;
    }

    public float width() {
        return width;
    }

    public LayoutStyle width(float value) {
        width = value;
        dirty = true;
        return this;
    }

    public float height() {
        return height;
    }

    public LayoutStyle height(float value) {
        height = value;
        dirty = true;
        return this;
    }

    public float minWidth() {
        return minWidth;
    }

    public LayoutStyle minWidth(float value) {
        minWidth = value;
        dirty = true;
        return this;
    }

    public float minHeight() {
        return minHeight;
    }

    public LayoutStyle minHeight(float value) {
        minHeight = value;
        dirty = true;
        return this;
    }

    public float rowGap() {
        return rowGap;
    }

    public float columnGap() {
        return columnGap;
    }

    public LayoutStyle gap(float value) {
        rowGap = value;
        columnGap = value;
        dirty = true;
        return this;
    }

    public LayoutStyle rowGap(float value) {
        rowGap = value;
        dirty = true;
        return this;
    }

    public LayoutStyle columnGap(float value) {
        columnGap = value;
        dirty = true;
        return this;
    }

    public float flexGrow() {
        return flexGrow;
    }

    public LayoutStyle flexGrow(float value) {
        flexGrow = value;
        dirty = true;
        return this;
    }

    public Position position() {
        return position;
    }

    public LayoutStyle position(Position value) {
        if (value == null) {
            throw new NullPointerException("position");
        }
        position = value;
        dirty = true;
        return this;
    }

    public Wrap wrap() {
        return wrap;
    }

    public LayoutStyle wrap(Wrap value) {
        if (value == null) {
            throw new NullPointerException("wrap");
        }
        wrap = value;
        dirty = true;
        return this;
    }

    public float insetLeft() {
        return insetLeft;
    }

    public float insetTop() {
        return insetTop;
    }

    public float insetRight() {
        return insetRight;
    }

    public float insetBottom() {
        return insetBottom;
    }

    public LayoutStyle inset(float left, float top, float right, float bottom) {
        insetLeft = left;
        insetTop = top;
        insetRight = right;
        insetBottom = bottom;
        dirty = true;
        return this;
    }

    public LayoutStyle left(float value) {
        insetLeft = value;
        dirty = true;
        return this;
    }

    public LayoutStyle top(float value) {
        insetTop = value;
        dirty = true;
        return this;
    }

    public LayoutStyle right(float value) {
        insetRight = value;
        dirty = true;
        return this;
    }

    public LayoutStyle bottom(float value) {
        insetBottom = value;
        dirty = true;
        return this;
    }

    public float maxWidth() {
        return maxWidth;
    }

    public LayoutStyle maxWidth(float value) {
        maxWidth = value;
        dirty = true;
        return this;
    }

    public float maxHeight() {
        return maxHeight;
    }

    public LayoutStyle maxHeight(float value) {
        maxHeight = value;
        dirty = true;
        return this;
    }

    public float flexShrink() {
        return flexShrink;
    }

    public LayoutStyle flexShrink(float value) {
        flexShrink = Math.max(0f, value);
        dirty = true;
        return this;
    }

    public Insets margin() {
        return margin;
    }

    public LayoutStyle margin(Insets value) {
        if (value == null) {
            margin.set(0f, 0f, 0f, 0f);
        } else {
            margin.set(value);
        }
        dirty = true;
        return this;
    }

    public Insets padding() {
        return padding;
    }

    public LayoutStyle padding(Insets value) {
        padding.set(value);
        dirty = true;
        return this;
    }

    public LayoutStyle copyFrom(LayoutStyle other) {
        direction = other.direction;
        alignItems = other.alignItems;
        justifyContent = other.justifyContent;
        position = other.position;
        wrap = other.wrap;
        width = other.width;
        height = other.height;
        minWidth = other.minWidth;
        minHeight = other.minHeight;
        maxWidth = other.maxWidth;
        maxHeight = other.maxHeight;
        rowGap = other.rowGap;
        columnGap = other.columnGap;
        flexGrow = other.flexGrow;
        flexShrink = other.flexShrink;
        insetLeft = other.insetLeft;
        insetTop = other.insetTop;
        insetRight = other.insetRight;
        insetBottom = other.insetBottom;
        padding.set(other.padding);
        margin.set(other.margin);
        dirty = true;
        return this;
    }

    public boolean consumeDirty() {
        boolean changed = dirty;
        dirty = false;
        return changed;
    }
}