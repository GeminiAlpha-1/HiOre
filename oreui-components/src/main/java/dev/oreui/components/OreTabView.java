package dev.oreui.components;

import dev.oreui.core.geom.Insets;
import dev.oreui.layout.LayoutStyle;
import dev.oreui.theme.Border;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Space;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;

public final class OreTabView extends OreWidget {
    private record Page(OreTabs.Tab tab, OreWidget widget) {
    }

    private final OreTabs tabs;
    private final OreSurface content;
    private final List<Page> pages = new ArrayList<>();
    private OreTabs.TabMetrics metrics;
    private Page current;
    private int selected;
    private IntConsumer onClose;
    private Runnable onAdd;
    private boolean closeable;

    public OreTabView(ComponentContext context, OreTabs.TabPlacement placement) {
        super(context);
        Objects.requireNonNull(placement, "placement");
        boolean vertical = placement.vertical();
        LayoutStyle.Direction direction = switch (placement) {
            case TOP -> LayoutStyle.Direction.COLUMN_REVERSE;
            case BOTTOM -> LayoutStyle.Direction.COLUMN;
            case LEFT -> LayoutStyle.Direction.ROW_REVERSE;
            case RIGHT -> LayoutStyle.Direction.ROW;
        };
        style().direction(direction)
                .width(SizeToken.TABVIEW_DEFAULT_WIDTH.value()).height(SizeToken.TOAST_WIDTH.value()).gap(0f);

        OreTabs.TabMetrics metrics = vertical
                ? OreTabs.TabMetrics.fixed(SizeToken.TAB_STRIP_WIDTH, SizeToken.TAB_HEIGHT_MD)
                : OreTabs.TabMetrics.fixed(SizeToken.TAB_WIDTH_MD, SizeToken.TAB_HEIGHT_MD);
        tabs = new OreTabs(context, placement, List.of());
        this.metrics = metrics;
        tabs.setMetrics(metrics);
        tabs.setSizing(OreTabs.TabSizing.EQUAL);
        tabs.setScrollable(true);
        tabs.setOnSelect(this::showPage);
        tabs.setOnClose(this::handleClose);

        content = new OreSurface(context, SurfaceVariant.CARD);
        content.style().padding(new Insets(
                Space.SM.value(), Space.SM.value(), Space.SM.value(), Space.SM.value()));
        content.style().gap(Space.XS.value());
        applyStripSize(vertical, metrics);

        // Children are laid out on a reverse main axis for TOP/LEFT: content is added first (and
        // painted last? no — strip is painted after content because it is the second child), the
        // strip occupies the main-axis start (top/left), and the page surface fills the remainder.
        addChild(content);
        addChild(tabs);
    }


    private void applyStripSize(boolean vertical, OreTabs.TabMetrics metrics) {
        float width = style().width();
        float height = style().height();
        Insets padding = content.style().padding();
        float tabWidth = vertical ? metrics.width() : width;
        float tabHeight = vertical ? height : metrics.height();
        float contentWidth = vertical
                ? Math.max(0f, width - metrics.width() - padding.left() - padding.right()) : width;
        float contentHeight = vertical ? height
                : Math.max(0f, height - metrics.height() - padding.top() - padding.bottom());
        if (tabs.style().width() != tabWidth) {
            tabs.style().width(tabWidth);
        }
        if (tabs.style().height() != tabHeight) {
            tabs.style().height(tabHeight);
        }
        if (tabs.style().minWidth() != tabWidth) {
            tabs.style().minWidth(tabWidth);
        }
        if (tabs.style().minHeight() != tabHeight) {
            tabs.style().minHeight(tabHeight);
        }
        if (tabs.style().flexGrow() != 0f) {
            tabs.style().flexGrow(0f);
        }
        if (content.style().width() != contentWidth) {
            content.style().width(contentWidth);
        }
        if (content.style().height() != contentHeight) {
            content.style().height(contentHeight);
        }
        if (content.style().flexGrow() != 0f) {
            content.style().flexGrow(0f);
        }
    }

    public OreTabs tabStrip() {
        return tabs;
    }

    public OreSurface content() {
        return content;
    }

    /**
     * Configures the content area variant/padding so page templates (TopNav/Sidebar) can reuse the
     * view without the fixed CARD + 8px defaults (P27).
     */
    public OreTabView setContentVariant(SurfaceVariant variant) {
        content.setVariant(variant);
        return this;
    }

    public OreTabView setContentPadding(Space padding) {
        int value = padding.value();
        content.style().padding(new Insets(value, value, value, value));
        return this;
    }

    public int pageCount() {
        return pages.size();
    }

    public int selected() {
        return selected;
    }

    public OreWidget page(int index) {
        return pages.get(index).widget();
    }

    public void addPage(OreTabs.Tab tab, OreWidget page) {
        Objects.requireNonNull(tab, "tab");
        Objects.requireNonNull(page, "page");
        OreTabs.Tab effective = closeable && !tab.closeable()
                ? new OreTabs.Tab(tab.label(), tab.icon(), true)
                : tab;
        pages.add(new Page(effective, page));
        tabs.addTab(effective);
        if (pages.size() == 1) {
            showPage(0);
        }
        markDirty();
    }

    public void addPage(dev.oreui.components.platform.IText label, OreWidget page) {
        addPage(OreTabs.Tab.of(label), page);
    }

    public void addPage(dev.oreui.components.platform.IText label, IconKey icon, OreWidget page) {
        addPage(OreTabs.Tab.of(label, icon), page);
    }

    public void removePage(int index) {
        if (index < 0 || index >= pages.size()) {
            return;
        }
        Page removed = pages.remove(index);
        boolean wasCurrent = current == removed;
        tabs.removeTab(index);
        if (wasCurrent) {
            content.removeChild(removed.widget());
            current = null;
        }
        if (pages.isEmpty()) {
            selected = 0;
            markDirty();
            return;
        }
        if (wasCurrent) {
            selected = Math.min(index, pages.size() - 1);
        } else if (index < selected) {
            selected--;
        }
        if (tabs.selected() != selected) {
            tabs.select(selected);
        }
        if (current == null || pages.get(selected) != current) {
            showPage(selected);
        }
        markDirty();
    }

    public void select(int index) {
        if (index < 0 || index >= pages.size()) {
            return;
        }
        if (index == selected) {
            showPage(index);
            return;
        }
        tabs.select(index);
        if (tabs.selected() == index) {
            showPage(index);
        }
    }

    public void setCloseable(boolean closeable) {
        this.closeable = closeable;
        for (int i = 0; i < pages.size(); i++) {
            Page page = pages.get(i);
            pages.set(i, new Page(new OreTabs.Tab(page.tab().label(), page.tab().icon(), closeable),
                    page.widget()));
        }
        tabs.setCloseableAll(closeable);
    }

    public boolean closeable() {
        return closeable;
    }

    public void setOnClose(IntConsumer onClose) {
        this.onClose = onClose;
    }

    public void setOnAdd(Runnable onAdd) {
        this.onAdd = onAdd;
        tabs.setOnAdd(onAdd == null ? null : () -> {
            if (this.onAdd != null) {
                this.onAdd.run();
            }
        });
    }

    public void setAddButtonVisible(boolean visible) {
        tabs.setAddButtonVisible(visible);
    }

    public void setSizing(OreTabs.TabSizing sizing) {
        tabs.setSizing(sizing);
    }

    public void setTextOrientation(OreTabs.TabTextOrientation orientation) {
        tabs.setTextOrientation(orientation);
    }

    public void setMetrics(OreTabs.TabMetrics metrics) {
        this.metrics = metrics;
        tabs.setMetrics(metrics);
        applyStripSize(tabs.placement().vertical(), metrics);
    }

    @Override
    public void syncFrames() {
        // Style width/height may be assigned after construction; re-derive strip/content sizes from
        // the live view size so the fixed main-axis split never goes stale (P31).
        applyStripSize(tabs.placement().vertical(), metrics);
        super.syncFrames();
    }

    public void setTabWidth(SizeToken width) {
        tabs.setTabWidth(width);
        if (tabs.placement().vertical()) {
            tabs.style().width(width.value());
        }
    }

    public void setTabHeight(SizeToken height) {
        tabs.setTabHeight(height);
        if (!tabs.placement().vertical()) {
            tabs.style().height(height.value());
        }
    }

    public void setScrollable(boolean scrollable) {
        tabs.setScrollable(scrollable);
    }

    private void handleClose(int index) {
        if (onClose != null) {
            onClose.accept(index);
            return;
        }
        removePage(index);
    }

    private void showPage(int index) {
        if (index < 0 || index >= pages.size()) {
            return;
        }
        Page next = pages.get(index);
        if (next == current) {
            selected = index;
            return;
        }
        if (current != null) {
            content.removeChild(current.widget());
        }
        content.addChild(next.widget());
        current = next;
        selected = index;
        markDirty();
    }
}