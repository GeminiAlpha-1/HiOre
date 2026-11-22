package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.layout.LayoutEngine;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.SizeToken;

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
    private final List<OreWidget> rows = new ArrayList<>();
    private final LayoutEngine rowEngine = new LayoutEngine();
    private float[] heights = new float[0];
    private float[] offsets = new float[1];
    private float scroll;
    private int firstIndex;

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
                if (row.layoutNode().style().width() != width) {
                    row.layoutNode().style().width(width);
                }
                measureRow(firstIndex + i, rowEngine.measureHeight(width));
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            int index = firstIndex + i;
            OreWidget row = rows.get(i);
            float top = bounds().y() + offsets[index] - scroll;
            row.layoutNode().frame().set(bounds().x() + BORDER, top, width, rowHeightAt(index));
            row.syncFrames();
        }
    }

    @Override
    public void update(float deltaSeconds) {
        super.update(deltaSeconds);
        for (OreWidget row : rows) {
            row.update(deltaSeconds);
        }
    }

    @Override
    public void setOverlayManager(OverlayManager overlayManager) {
        super.setOverlayManager(overlayManager);
        for (OreWidget row : rows) {
            row.setOverlayManager(overlayManager);
        }
    }

    @Override
    public boolean wheel(int delta) {
        setScroll(scroll - delta * estimatedRowHeight);
        return true;
    }

    @Override
    public boolean pointerDown(float x, float y) {
        OreWidget row = rowAt(y);
        return row != null && row.pointerDown(x, y);
    }

    @Override
    public boolean pointerUp(float x, float y) {
        OreWidget row = rowAt(y);
        return row != null && row.pointerUp(x, y);
    }

    @Override
    public boolean pointerMove(float x, float y) {
        OreWidget row = rowAt(y);
        return row != null && row.pointerMove(x, y);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        fill(ctx, ColorRole.SURFACE_SUNKEN, bounds().x(), bounds().y(), bounds().width(), bounds().height());
        outline(ctx, ColorRole.BORDER_OUTER, bounds().x(), bounds().y(),
                bounds().width(), bounds().height(), BORDER);
        ctx.pushClip(bounds());
        try {
            for (OreWidget row : rows) {
                row.renderBackground(ctx);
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
            for (OreWidget row : rows) {
                row.renderForeground(ctx);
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
        float content = totalHeight();
        if (content <= 0f) {
            return;
        }
        float thumbHeight = Math.max(SizeToken.SCROLLBAR_MIN_THUMB.value(),
                height * (height / Math.max(height, content)));
        float maxScroll = Math.max(Border.HAIRLINE.value(), content - height);
        float offset = (height - thumbHeight) * (scroll / maxScroll);
        fill(ctx, ColorRole.SCROLL_THUMB, x, y + offset, trackWidth, thumbHeight);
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
            OreWidget row = cache.get(i);
            if (row == null) {
                row = factory.create(context, items.get(i));
                if (row == null) {
                    throw new IllegalStateException("row factory returned null");
                }
                cache.put(i, row);
                row.setOverlayManager(overlayManager());
            }
            rows.add(row);
        }
    }

    private OreWidget rowAt(float y) {
        int index = findIndex(y - bounds().y() + scroll);
        int offset = index - firstIndex;
        return offset >= 0 && offset < rows.size() ? rows.get(offset) : null;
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