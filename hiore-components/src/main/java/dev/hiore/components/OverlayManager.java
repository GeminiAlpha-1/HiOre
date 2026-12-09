package dev.hiore.components;

import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.core.geom.Rect2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Overlay stack with explicit layers (P26-7A). Rendering and event dispatch walk from the highest
 * layer down; every overlay is isolated so one broken overlay cannot abort the frame. Tooltips are
 * globally unique and toasts follow a bounded queue policy.
 */
public final class OverlayManager {
    public enum Layer {
        CONTENT,
        POPUP,
        TOOLTIP,
        TOAST,
        MODAL
    }

    private static final int MAX_TOASTS = 3;

    private final List<Entry> entries = new ArrayList<>();
    private final List<WidgetFailure> failures = new ArrayList<>();
    private final Rect2f lastViewport = new Rect2f();
    private boolean hasViewport;

    public void push(OreWidget overlay) {
        push(overlay, Layer.CONTENT);
    }

    public void push(OreWidget overlay, Layer layer) {
        if (overlay == null) {
            return;
        }
        remove(overlay);
        if (layer == Layer.TOOLTIP) {
            entries.removeIf(entry -> entry.layer() == Layer.TOOLTIP);
        } else if (layer == Layer.TOAST && overlay instanceof OreToast toast) {
            applyToastPolicy(toast);
        }
        entries.add(new Entry(overlay, layer));
        sortByLayer();
        if (overlay instanceof OreModal modal && hasViewport) {
            // Lay a freshly pushed modal out immediately so its first frame is not 0x0 (E3).
            modal.setViewport(lastViewport);
            modal.layoutContent();
        } else if (overlay instanceof OreModSwitcherDrawer drawer && hasViewport) {
            drawer.setViewport(lastViewport);
        }
    }

    /**
     * Updates every modal's viewport and re-lays its content for the current frame (E3). Called from
     * {@link ComponentTree#layout(Rect2f)} after the tree has been laid out.
     */
    public void layout(Rect2f viewport) {
        if (viewport == null) {
            return;
        }
        lastViewport.set(viewport.x(), viewport.y(), viewport.width(), viewport.height());
        hasViewport = true;
        for (Entry entry : entries) {
            if (entry.widget() instanceof OreModal modal) {
                modal.setViewport(viewport);
                modal.layoutContent();
            } else if (entry.widget() instanceof OreModSwitcherDrawer drawer) {
                drawer.setViewport(viewport);
            }
        }
    }

    public void remove(OreWidget overlay) {
        entries.removeIf(entry -> entry.widget() == overlay);
    }

    public OreWidget top() {
        return entries.isEmpty() ? null : entries.get(entries.size() - 1).widget();
    }

    public List<OreWidget> overlays() {
        List<OreWidget> widgets = new ArrayList<>(entries.size());
        for (Entry entry : entries) {
            widgets.add(entry.widget());
        }
        return widgets;
    }

    public List<WidgetFailure> failures() {
        return List.copyOf(failures);
    }

    /**
     * Advances every overlay with per-overlay isolation. Expired toasts are removed so the bounded
     * queue drains without help from the caller (P30-7).
     */
    public void update(float deltaSeconds) {
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry entry = entries.get(i);
            try {
                entry.widget().update(deltaSeconds);
            } catch (Throwable throwable) {
                quarantine(entry, "overlayUpdate", throwable);
                continue;
            }
            if (entry.layer() == Layer.TOAST && entry.widget() instanceof OreToast toast
                    && toast.remaining() <= 0f) {
                entries.remove(i);
            }
        }
    }

    /**
     * Closes the topmost dismissible overlay (popup or modal). Content/tooltip/toast layers are not
     * closed by Esc so ephemeral feedback keeps its own lifetime (ADR-12/ADR-23).
     */
    public boolean closeTop() {
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry entry = entries.get(i);
            OreWidget widget = entry.widget();
            if (widget instanceof OreModal modal) {
                if (!modal.isOpen()) {
                    // Drop stale closed entries without treating them as this close's result (E3).
                    entries.remove(i);
                    continue;
                }
                if (entry.layer() == Layer.POPUP || entry.layer() == Layer.MODAL) {
                    modal.setOpen(false);
                    entries.remove(i);
                    return true;
                }
                continue;
            }
            if (widget instanceof OreModSwitcherDrawer drawer) {
                if (!drawer.isOpen()) {
                    entries.remove(i);
                    continue;
                }
                if (entry.layer() == Layer.POPUP || entry.layer() == Layer.MODAL) {
                    drawer.setOpen(false);
                    entries.remove(i);
                    return true;
                }
                continue;
            }
            if (entry.layer() != Layer.POPUP && entry.layer() != Layer.MODAL) {
                continue;
            }
            entries.remove(i);
            return true;
        }
        return false;
    }

    public OreModal topModal() {
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry entry = entries.get(i);
            if (entry.layer() == Layer.MODAL && entry.widget() instanceof OreModal modal
                    && modal.isOpen()) {
                return modal;
            }
        }
        return null;
    }

    private OreModSwitcherDrawer topOpenDrawer() {
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry entry = entries.get(i);
            if (entry.layer() == Layer.MODAL && entry.widget() instanceof OreModSwitcherDrawer drawer
                    && drawer.isOpen()) {
                return drawer;
            }
        }
        return null;
    }

    /**
     * Renders all overlays as a single late stratum, background and foreground per entry, so an
     * overlay is never split by the host's own foreground text (P7-3/P7-4). Entries are visited in
     * layer order; one broken overlay is isolated.
     */
    public void render(IRenderContext ctx) {
        for (Entry entry : entries) {
            try {
                entry.widget().renderBackground(ctx);
                entry.widget().renderForeground(ctx);
            } catch (Throwable throwable) {
                quarantine(entry, "overlayRender", throwable);
            }
        }
    }

    public boolean dispatch(IInputEvent event) {
        OreModal modal = topModal();
        if (modal != null) {
            // A modal is exclusive: the topmost open modal intercepts every event (E3).
            if (event.kind() == IInputEvent.Kind.KEY_DOWN && event.code() == KeyCodes.ESCAPE) {
                modal.setOpen(false);
                remove(modal);
                return true;
            }
            try {
                boolean handled = modal.handleEvent(event);
                if (!modal.isOpen()) {
                    remove(modal);
                }
                return handled;
            } catch (Throwable throwable) {
                quarantineEntryFor(modal, "overlayInput", throwable);
                return true;
            }
        }
        OreModSwitcherDrawer drawer = topOpenDrawer();
        if (drawer != null) {
            // An open drawer is exclusive like a modal: it intercepts every event, no passthrough.
            if (event.kind() == IInputEvent.Kind.KEY_DOWN && event.code() == KeyCodes.ESCAPE) {
                drawer.setOpen(false);
                remove(drawer);
                return true;
            }
            try {
                boolean handled = drawer.handleEvent(event);
                if (!drawer.isOpen()) {
                    remove(drawer);
                }
                return handled;
            } catch (Throwable throwable) {
                quarantineEntryFor(drawer, "overlayInput", throwable);
                return true;
            }
        }
        for (int i = entries.size() - 1; i >= 0; i--) {
            OreWidget overlay = entries.get(i).widget();
            if (event.kind() == IInputEvent.Kind.KEY_DOWN) {
                continue;
            }
            if (!overlay.contains(event.x(), event.y())) {
                if (event.kind() == IInputEvent.Kind.POINTER_DOWN) {
                    try {
                        if (overlay.pointerDownOutside(event.x(), event.y())) {
                            return true;
                        }
                    } catch (Throwable throwable) {
                        quarantine(entries.get(i), "overlayDismiss", throwable);
                    }
                }
                continue;
            }
            try {
                boolean handled = switch (event.kind()) {
                    case POINTER_DOWN -> overlay.pointerDown(event.x(), event.y());
                    case POINTER_UP -> overlay.pointerUp(event.x(), event.y());
                    case POINTER_MOVE -> overlay.pointerMove(event.x(), event.y());
                    case WHEEL -> overlay.wheel(event.code());
                    default -> false;
                };
                if (handled) {
                    return true;
                }
            } catch (Throwable throwable) {
                quarantine(entries.get(i), "overlayInput", throwable);
            }
        }
        return false;
    }

    private void quarantineEntryFor(OreWidget widget, String phase, Throwable cause) {
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (entries.get(i).widget() == widget) {
                quarantine(entries.get(i), phase, cause);
                return;
            }
        }
        failures.add(new WidgetFailure(widget, phase, cause));
    }

    private boolean dispatchKey(OreModal modal, IInputEvent event) {
        if (event.code() == KeyCodes.ESCAPE) {
            modal.setOpen(false);
            remove(modal);
            return true;
        }
        List<OreWidget> scope = new ArrayList<>();
        collectFocusables(modal, scope);
        if (scope.isEmpty()) {
            return false;
        }
        if (event.code() == KeyCodes.TAB) {
            OreWidget current = null;
            for (OreWidget widget : scope) {
                if (widget.isFocused()) {
                    current = widget;
                    break;
                }
            }
            int index = current == null ? -1 : scope.indexOf(current);
            int next = (index + 1) % scope.size();
            for (OreWidget widget : scope) {
                widget.setFocused(false);
            }
            scope.get(next).setFocused(true);
            return true;
        }
        return modal.keyPressed(event.code(), event.modifiers());
    }

    private static void collectFocusables(OreWidget widget, List<OreWidget> out) {
        if (widget.isQuarantined()) {
            return;
        }
        if (widget.isFocusable()) {
            out.add(widget);
        }
        for (OreWidget child : widget.children()) {
            collectFocusables(child, out);
        }
    }

    private void applyToastPolicy(OreToast toast) {
        int toasts = 0;
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry entry = entries.get(i);
            if (entry.layer() != Layer.TOAST || !(entry.widget() instanceof OreToast existing)) {
                continue;
            }
            if (toast.severity() == ToastSeverity.ERROR && existing.severity() != ToastSeverity.ERROR) {
                entries.remove(i);
                continue;
            }
            if (existing.key().equals(toast.key())) {
                entries.remove(i);
                continue;
            }
            toasts++;
        }
        while (toasts >= MAX_TOASTS) {
            if (!removeOldestToast()) {
                break;
            }
            toasts--;
        }
    }

    private boolean removeOldestToast() {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).layer() == Layer.TOAST) {
                entries.remove(i);
                return true;
            }
        }
        return false;
    }

    private void quarantine(Entry entry, String phase, Throwable cause) {
        failures.add(new WidgetFailure(entry.widget(), phase, cause));
        entries.remove(entry);
    }

    private void sortByLayer() {
        for (int i = 1; i < entries.size(); i++) {
            Entry current = entries.get(i);
            int j = i - 1;
            while (j >= 0 && entries.get(j).layer().ordinal() > current.layer().ordinal()) {
                entries.set(j + 1, entries.get(j));
                j--;
            }
            entries.set(j + 1, current);
        }
    }

    private record Entry(OreWidget widget, Layer layer) {
    }
}