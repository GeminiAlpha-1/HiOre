package dev.hiore.components;

import dev.hiore.components.platform.IRenderContext;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutEngine;
import dev.hiore.theme.Border;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.SizeToken;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Virtualised list. {@code FIXED} uses index * rowHeight; {@code ESTIMATED} keeps a prefix-sum of
 * measured heights (incrementally updated) so scrolling stays anchored while rows are measured
 * (P26-7B).
 */
public final class OreVirtualList<T> extends OreWidget {
    private static final float BORDER = Border.HAIRLINE.value();
    private static final float SCROLLBAR_PAD = Border.THICK.value();
    private static final float HEIGHT_EPSILON = 0.5f;

    private final RowHeightPolicy policy;
    private final float estimatedRowHeight;
    private final List<T> items;
    private final VirtualRowFactory<T> factory;
    private final Map<Integer, OreWidget> cache = new HashMap<>();
    // Failed slots retain their height and stay disabled across eviction until setItems.
    private final Map<Integer, WidgetFailure> rowFailures = new HashMap<>();
    private final List<OreWidget> rows = new ArrayList<>();
    private final LayoutEngine rowEngine = new LayoutEngine();
    private float[] heights = new float[0];
    private float[] offsets = new float[1];
    private float scroll;
    private int firstIndex;
    private final Rect2f thumb = new Rect2f();
    private boolean draggingThumb;
    private float dragOffset;

    public OreVirtualList(ComponentContext context, RowHeightPolicy policy, float rowHeight,
                          List<T> items, VirtualRowFactory<T> factory) {
        super(context);
        if (rowHeight <= 0f) {
            throw new IllegalArgumentException("rowHeight must be positive");
        }
        this.policy = policy;
        this.estimatedRowHeight = rowHeight;
        this.items = new ArrayList<>(items);
        this.factory = factory;
        rebuildHeights();
    }

    public RowHeightPolicy policy() {
        return policy;
    }

    public float rowHeight() {
        return estimatedRowHeight;
    }

    public float scroll() {
        return scroll;
    }

    public int instantiatedRows() {
        return rows.size();
    }

    public int firstVisibleIndex() {
        return firstIndex;
    }

    /**
     * Total content height derived from the prefix sums (estimated rows update incrementally).
     */
    public float contentHeight() {
        return totalHeight();
    }

    public void setItems(List<T> next) {
        rowFailures.clear();
        items.clear();
        items.addAll(next);
        cache.clear();
        rows.clear();
        rebuildHeights();
        scroll = clampScroll(scroll);
        rebuild();
        markDirty();
    }

    public void setScroll(float offset) {
        scroll = clampScroll(offset);
        rebuild();
        if (!bounds().isEmpty()) {
            syncFrames();
        }
    }

    /**
     * Reports a measured row height. Only meaningful for {@code ESTIMATED}; prefix sums are updated
     * incrementally so already-visible rows keep their position (anchor).
     */
    public void setMeasuredHeight(int index, float height) {
        measureRow(index, height);
    }

    @Override
    public void syncFrames() {
        super.syncFrames();
        rebuild();
        float width = Math.max(Border.HAIRLINE.value(), bounds().width() - BORDER * Border.THICK.value());
        if (policy == RowHeightPolicy.ESTIMATED) {
            for (int i = 0; i < rows.size(); i++) {
                OreWidget row = rows.get(i);
                if (row == null || row.isQuarantined()) {
                    continue;
                }
                try {
                    if (row.layoutNode().style().width() != width) {
                        row.layoutNode().style().width(width);
                    }
                    measureRow(firstIndex + i, rowEngine.measureHeight(width));
                } catch (Throwable throwable) {
                    failRow(firstIndex + i, row, "measure", throwable);
                }
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            int index = firstIndex + i;
            OreWidget row = rows.get(i);
            if (row == null || row.isQuarantined()) {
                continue;
            }
            try {
                float top = bounds().y() + offsets[index] - scroll;
                row.layoutNode().frame().set(bounds().x() + BORDER, top, width, rowHeightAt(index));
                row.syncFrames();
            } catch (Throwable throwable) {
                failRow(firstIndex + i, row, "layout", throwable);
            }
        }
    }

    @Override
    public void update(float deltaSeconds) {
        super.update(deltaSeconds);
        for (int i = 0; i < rows.size(); i++) {
            OreWidget row = rows.get(i);
            if (row == null || row.isQuarantined()) {
                continue;
            }
            try {
                row.update(deltaSeconds);
            } catch (Throwable throwable) {
                failRow(firstIndex + i, row, "update", throwable);
            }
        }
    }

    @Override
    public void setOverlayManager(OverlayManager overlayManager) {
        super.setOverlayManager(overlayManager);
        for (int i = 0; i < rows.size(); i++) {
            OreWidget row = rows.get(i);
            if (row == null || row.isQuarantined()) {
                continue;
            }
            try {
                row.setOverlayManager(overlayManager);
            } catch (Throwable throwable) {
                failRow(firstIndex + i, row, "setOverlayManager", throwable);
            }
        }
    }

    @Override
    public boolean wheel(int delta) {
        setScroll(scroll - delta * estimatedRowHeight);
        return true;
    }

    @Override
    public OreWidget hitTest(float x, float y) {
        // Rows span the full width and would otherwise swallow clicks on the track; a press on the
        // scrollbar column must resolve to the list itself so the thumb can be dragged.
        if (scrollable() && contains(x, y) && overScrollbar(x)) {
            return this;
        }
        return super.hitTest(x, y);
    }

    @Override
    public boolean pointerDown(float x, float y) {
        if (!bounds().contains(x, y)) {
            return false;
        }
        if (scrollable() && overScrollbar(x)) {
            updateThumb();
            if (thumb.contains(x, y)) {
                draggingThumb = true;
                dragOffset = y - thumb.y();
            } else {
                scrollThumbTo(y - thumb.height() * 0.5f);
                draggingThumb = true;
                dragOffset = thumb.height() * 0.5f;
            }
            return true;
        }
        return dispatchRow(x, y, Pointer.DOWN);
    }

    @Override
    public boolean pointerUp(float x, float y) {
        if (draggingThumb) {
            draggingThumb = false;
            return true;
        }
        return dispatchRow(x, y, Pointer.UP);
    }

    @Override
    public boolean pointerMove(float x, float y) {
        if (draggingThumb) {
            scrollThumbTo(y - dragOffset);
            return true;
        }
        return dispatchRow(x, y, Pointer.MOVE);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        fill(ctx, ColorRole.SURFACE_SUNKEN, bounds().x(), bounds().y(), bounds().width(), bounds().height());
        outline(ctx, ColorRole.BORDER_OUTER, bounds().x(), bounds().y(),
                bounds().width(), bounds().height(), BORDER);
        ctx.pushClip(bounds());
        try {
            for (int i = 0; i < rows.size(); i++) {
                OreWidget row = rows.get(i);
                if (row == null || row.isQuarantined()) {
                    continue;
                }
                try {
                    row.renderBackground(ctx);
                } catch (Throwable throwable) {
                    failRow(firstIndex + i, row, "renderBackground", throwable);
                }
            }
        } finally {
            ctx.popClip();
        }
        drawScrollbar(ctx);
    }

    @Override
    public void renderForeground(IRenderContext ctx) {
        ctx.pushClip(bounds());
        try {
            for (int i = 0; i < rows.size(); i++) {
                OreWidget row = rows.get(i);
                if (row == null || row.isQuarantined()) {
                    continue;
                }
                try {
                    row.renderForeground(ctx);
                } catch (Throwable throwable) {
                    failRow(firstIndex + i, row, "renderForeground", throwable);
                }
            }
        } finally {
            ctx.popClip();
        }
    }

    private void drawScrollbar(IRenderContext ctx) {
        float trackWidth = SizeToken.SCROLLBAR_W.value();
        float x = bounds().right() - trackWidth - SCROLLBAR_PAD;
        float y = bounds().y() + BORDER;
        float height = bounds().height() - BORDER * Border.THICK.value();
        fill(ctx, ColorRole.SCROLL_TRACK, x, y, trackWidth, height);
        if (totalHeight() <= 0f) {
            return;
        }
        updateThumb();
        fill(ctx, draggingThumb ? ColorRole.SCROLL_THUMB_HOVER : ColorRole.SCROLL_THUMB,
                thumb.x(), thumb.y(), thumb.width(), thumb.height());
    }

    private boolean overScrollbar(float x) {
        return x >= bounds().right() - SizeToken.SCROLLBAR_W.value() - SCROLLBAR_PAD;
    }

    private boolean scrollable() {
        return totalHeight() > bounds().height() + HEIGHT_EPSILON;
    }

    private void updateThumb() {
        float trackWidth = SizeToken.SCROLLBAR_W.value();
        float trackX = bounds().right() - trackWidth - SCROLLBAR_PAD;
        float trackY = bounds().y() + BORDER;
        float trackHeight = bounds().height() - BORDER * Border.THICK.value();
        float content = totalHeight();
        if (content <= 0f || trackHeight <= 0f) {
            thumb.set(trackX, trackY, trackWidth, 0f);
            return;
        }
        float thumbHeight = Math.max(SizeToken.SCROLLBAR_MIN_THUMB.value(),
                trackHeight * (trackHeight / Math.max(trackHeight, content)));
        float maxScroll = Math.max(Border.HAIRLINE.value(), content - trackHeight);
        float offset = (trackHeight - thumbHeight) * (scroll / maxScroll);
        thumb.set(trackX, trackY + offset, trackWidth, thumbHeight);
    }

    private void scrollThumbTo(float thumbTop) {
        updateThumb();
        float trackY = bounds().y() + BORDER;
        float trackHeight = bounds().height() - BORDER * Border.THICK.value();
        float content = totalHeight();
        float maxScroll = Math.max(Border.HAIRLINE.value(), content - trackHeight);
        float travel = Math.max(Border.HAIRLINE.value(), trackHeight - thumb.height());
        float ratio = Math.max(0f, Math.min(1f, (thumbTop - trackY) / travel));
        setScroll(ratio * maxScroll);
    }

    private void rebuild() {
        if (items.isEmpty()) {
            rows.clear();
            cache.clear();
            firstIndex = 0;
            return;
        }
        float height = bounds().height() > 0f ? bounds().height() : estimatedRowHeight;
        int visible = Math.max(1, (int) Math.ceil(height / Math.max(Border.HAIRLINE.value(), estimatedRowHeight)));
        int first = Math.max(0, findIndex(scroll) - 1);
        int last = Math.min(items.size() - 1, first + visible + 1);
        if (firstIndex == first && rows.size() == last - first + 1) {
            return;
        }
        Iterator<Map.Entry<Integer, OreWidget>> iterator = cache.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, OreWidget> entry = iterator.next();
            if (entry.getKey() < first || entry.getKey() > last) {
                iterator.remove();
            }
        }
        rows.clear();
        firstIndex = first;
        for (int i = first; i <= last; i++) {
            if (rowFailures.containsKey(i)) {
                rows.add(null);
                continue;
            }
            OreWidget row = cache.get(i);
            if (row == null) {
                try {
                    row = factory.create(context, items.get(i));
                    if (row == null) {
                        throw new IllegalStateException("row factory returned null");
                    }
                    row.setOverlayManager(overlayManager());
                    cache.put(i, row);
                } catch (Throwable throwable) {
                    failRow(i, row, "create", throwable);
                    row = null;
                }
            }
            rows.add(row);
        }
    }

    private enum Pointer {
        DOWN, UP, MOVE
    }

    private boolean dispatchRow(float x, float y, Pointer action) {
        int index = findIndex(y - bounds().y() + scroll);
        int offset = index - firstIndex;
        OreWidget row = offset >= 0 && offset < rows.size() ? rows.get(offset) : null;
        if (row == null || row.isQuarantined()) {
            return false;
        }
        try {
            return switch (action) {
                case DOWN -> row.pointerDown(x, y);
                case UP -> row.pointerUp(x, y);
                case MOVE -> row.pointerMove(x, y);
            };
        } catch (Throwable throwable) {
            failRow(index, row, action.name(), throwable);
            return false;
        }
    }

    private void failRow(int index, OreWidget row, String phase, Throwable cause) {
        String location = "row[" + index + "]." + phase;
        if (row == null) {
            rowFailures.put(index, new WidgetFailure(this, location, cause));
        } else {
            row.quarantine(location, cause);
            rowFailures.put(index, row.failure());
        }
    }

    void collectRowFailures(List<WidgetFailure> failures) {
        failures.addAll(rowFailures.values());
    }

    private void rebuildHeights() {
        int count = items.size();
        heights = new float[count];
        offsets = new float[count + 1];
        for (int i = 0; i < count; i++) {
            heights[i] = estimatedRowHeight;
        }
        for (int i = 0; i < count; i++) {
            offsets[i + 1] = offsets[i] + heights[i];
        }
    }

    private void measureRow(int index, float measured) {
        if (policy != RowHeightPolicy.ESTIMATED || index < 0 || index >= heights.length) {
            return;
        }
        if (measured <= 0f || Math.abs(measured - heights[index]) < HEIGHT_EPSILON) {
            return;
        }
        float delta = measured - heights[index];
        heights[index] = measured;
        for (int i = index + 1; i < offsets.length; i++) {
            offsets[i] += delta;
        }
    }

    private float rowHeightAt(int index) {
        return index >= 0 && index < heights.length ? heights[index] : estimatedRowHeight;
    }

    private float totalHeight() {
        return offsets.length == 0 ? 0f : offsets[offsets.length - 1];
    }

    private int findIndex(float value) {
        int low = 0;
        int high = items.size() - 1;
        int result = 0;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            if (offsets[mid] <= value) {
                result = mid;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return result;
    }

    private float clampScroll(float value) {
        float content = totalHeight();
        float height = bounds().height() > 0f ? bounds().height() : content;
        return Math.max(0f, Math.min(Math.max(0f, content - height), value));
    }
}