package dev.hiore.components;

import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutEngine;

import java.util.ArrayList;
import java.util.List;

public final class ComponentTree {
    private static final int SHIFT_MODIFIER = 1;
    private static final float DIRECTION_EPSILON = 1f;

    private final OreWidget root;
    private final LayoutEngine engine = new LayoutEngine();
    private final OverlayManager overlayManager = new OverlayManager();
    private final List<OreWidget> focusables = new ArrayList<>();

    private final List<WidgetFailure> rootFailures = new ArrayList<>();
    private OreWidget focused;
    private boolean autoFocus = true;
    private OreWidget captured;

    /** Embedded scenes can yield keyboard focus until clicked or tabbed into. */
    public void clearFocus() {
        autoFocus = false;
        setFocused(null);
    }
    private OreWidget hovered;

    public ComponentTree(OreWidget root) {
        if (root == null) {
            throw new NullPointerException("root");
        }
        this.root = root;
        root.setOverlayManager(overlayManager);
        engine.setRoot(root.layoutNode());
    }

    public OverlayManager overlayManager() {
        return overlayManager;
    }

    public OreWidget root() {
        return root;
    }

    public OreWidget focused() {
        return focused;
    }

    public List<WidgetFailure> failures() {
        List<WidgetFailure> failures = new ArrayList<>(rootFailures);
        collectFailures(root, failures);
        failures.addAll(overlayManager.failures());
        return List.copyOf(failures);
    }

    public void layout(Rect2f viewport) {
        if (root.isQuarantined()) {
            return;
        }
        try {
            engine.compute(viewport);
            root.syncFrames();
            // A scroll pane can discover a smaller natural minimum during frame sync.
            // Resolve that change before hit testing, with a bounded second pass.
            if (root.layoutNode().isDirty()) {
                engine.compute(viewport);
                root.syncFrames();
            }
        } catch (Throwable throwable) {
            if (rootFailures.isEmpty()) {
                rootFailures.add(new WidgetFailure(root, "layout", throwable));
            }
            overlayManager.layout(viewport);
            layoutChildrenIndividually(viewport);
            return;
        }
        overlayManager.layout(viewport);
        collectFocusables(root);
        if (!focusables.contains(focused)) {
            setFocused(null);
            if (autoFocus && !focusables.isEmpty()) {
                setFocused(focusables.get(0));
            }
        }
    }

    /**
     * Fallback when the whole-tree layout fails: each child is laid out on its own so one broken
     * subtree does not take its siblings down with it (P26-7A).
     */
    private void layoutChildrenIndividually(Rect2f viewport) {
        for (OreWidget child : root.children()) {
            if (child.isQuarantined()) {
                continue;
            }
            try {
                LayoutEngine childEngine = new LayoutEngine();
                childEngine.setRoot(child.layoutNode());
                childEngine.compute(viewport);
                child.syncFrames();
            } catch (Throwable throwable) {
                child.quarantine("layout", throwable);
            }
        }
    }

    public void update(float deltaSeconds) {
        if (!root.isQuarantined()) {
            try {
                root.update(deltaSeconds);
            } catch (Throwable throwable) {
                root.quarantine("update", throwable);
            }
        }
        overlayManager.update(deltaSeconds);
    }

    /**
     * Marks the tree dirty so the next layout pass re-resolves geometry after a viewport, language
     * or resource reload (P30-12). Text coherency additionally requires the platform text measurer
     * to drop its glyph cache.
     */
    public void invalidate() {
        root.markDirty();
    }

    public void renderBackground(IRenderContext ctx) {
        if (!root.isQuarantined()) {
            try {
                root.renderBackground(ctx);
            } catch (Throwable throwable) {
                root.quarantine("renderBackground", throwable);
            }
        }
    }

    public void renderForeground(IRenderContext ctx) {
        if (!root.isQuarantined()) {
            try {
                root.renderForeground(ctx);
            } catch (Throwable throwable) {
                root.quarantine("renderForeground", throwable);
            }
        }
        overlayManager.render(ctx);
    }

    public boolean dispatch(IInputEvent event) {
        if (event == null) {
            return false;
        }
        if (overlayManager.dispatch(event)) {
            return true;
        }
        if (event.kind() == IInputEvent.Kind.KEY_DOWN && overlayManager.topModal() != null) {
            return true;
        }
        switch (event.kind()) {
            case POINTER_DOWN -> {
                OreWidget target = root.hitTest(event.x(), event.y());
                if (target == null) {
                    clearFocus();
                    return false;
                }
                updateHover(target);
                boolean focusable;
                try {
                    focusable = target.isFocusable();
                } catch (Throwable throwable) {
                    target.quarantine("isFocusable", throwable);
                    return false;
                }
                if (focusable) {
                    setFocused(target);
                } else {
                    OreWidget parent = target.parent();
                    while (parent != null && !(parent instanceof OreScrollPane pane && pane.scrollable())) {
                        parent = parent.parent();
                    }
                    if (parent == null) {
                        clearFocus();
                    } else {
                        setFocused(parent);
                    }
                }
                boolean capture;
                try {
                    capture = target.pointerDown(event.x(), toLocalY(target, event.y()));
                } catch (Throwable throwable) {
                    target.quarantine("pointerDown", throwable);
                    return false;
                }
                if (capture) {
                    captured = target;
                }
                return capture;
            }
            case POINTER_MOVE -> {
                if (captured != null) {
                    try {
                        return captured.pointerMove(event.x(), toLocalY(captured, event.y()));
                    } catch (Throwable throwable) {
                        captured.quarantine("pointerMove", throwable);
                        captured = null;
                        return false;
                    }
                }
                OreWidget target = root.hitTest(event.x(), event.y());
                updateHover(target);
                if (target != null) {
                    try {
                        target.pointerMove(event.x(), toLocalY(target, event.y()));
                    } catch (Throwable throwable) {
                        target.quarantine("pointerMove", throwable);
                    }
                }
                return false;
            }
            case POINTER_UP -> {
                OreWidget target = captured != null ? captured : root.hitTest(event.x(), event.y());
                captured = null;
                if (target == null) {
                    return false;
                }
                try {
                    return target.pointerUp(event.x(), toLocalY(target, event.y()));
                } catch (Throwable throwable) {
                    target.quarantine("pointerUp", throwable);
                    return false;
                }
            }
            case KEY_DOWN -> {
                return dispatchKey(event);
            }
            case CHAR_TYPED -> {
                if (focused == null) {
                    return false;
                }
                try {
                    return focused.charTyped(event.character());
                } catch (Throwable throwable) {
                    focused.quarantine("charTyped", throwable);
                    return false;
                }
            }
            case WHEEL -> {
                OreWidget target = captured != null ? captured : root.hitTest(event.x(), event.y());
                for (OreWidget current = target; current != null; current = current.parent()) {
                    if (current.isQuarantined()) {
                        continue;
                    }
                    try {
                        if (current.wheel(event.code())) {
                            return true;
                        }
                    } catch (Throwable throwable) {
                        current.quarantine("wheel", throwable);
                    }
                }
                return false;
            }
            default -> {
                return false;
            }
        }
    }

    /**
     * Maps a root/screen y into the target widget's local input space by accumulating the input
     * offsets of the target and its ancestors. Scroll containers set this offset on their content
     * so pointer events line up with the renderer's translation (P46).
     */
    private static float toLocalY(OreWidget target, float y) {
        float local = y;
        for (OreWidget node = target; node != null; node = node.parent()) {
            local += node.inputOffsetY();
        }
        return local;
    }

    private boolean dispatchKey(IInputEvent event) {
        if (event.code() == KeyCodes.TAB) {
            return focusNext((event.modifiers() & SHIFT_MODIFIER) != 0);
        }
        if (focused instanceof OreTextField && (event.code() == KeyCodes.LEFT || event.code() == KeyCodes.RIGHT)) {
            return dispatchFocusedKey(event);
        }
        if (isDirection(event.code())) {
            return focusDirectional(focusables, event.code());
        }
        return dispatchFocusedKey(event);
    }

    private boolean dispatchFocusedKey(IInputEvent event) {
        if (focused == null) {
            return false;
        }
        try {
            return focused.keyPressed(event.code(), event.modifiers());
        } catch (Throwable throwable) {
            focused.quarantine("keyPressed", throwable);
            return false;
        }
    }

    private static boolean isDirection(int key) {
        return key == KeyCodes.LEFT || key == KeyCodes.RIGHT
                || key == KeyCodes.UP || key == KeyCodes.DOWN;
    }

    private void updateHover(OreWidget target) {
        if (target != null && target.isQuarantined()) {
            target = null;
        }
        if (hovered == target) {
            return;
        }
        OreWidget previous = hovered;
        hovered = target;
        if (previous != null && !previous.isQuarantined()) {
            try {
                previous.setHovered(false);
            } catch (Throwable throwable) {
                previous.quarantine("setHovered", throwable);
            }
        }
        if (hovered != null) {
            try {
                hovered.setHovered(true);
            } catch (Throwable throwable) {
                hovered.quarantine("setHovered", throwable);
            }
        }
    }

    private boolean focusNext(boolean reverse) {
        if (focusables.isEmpty()) {
            return false;
        }
        int index = focused == null ? (reverse ? 0 : -1) : focusables.indexOf(focused);
        int step = reverse ? -1 : 1;
        int next = Math.floorMod(index + step, focusables.size());
        setFocused(focusables.get(next));
        return true;
    }

    /**
     * Spatial navigation: picks the nearest focusable in the requested direction, weighting the
     * perpendicular offset so a straight neighbour always wins over a diagonal one (P26-7A).
     */
    private boolean focusDirectional(List<OreWidget> scope, int key) {
        if (scope.isEmpty()) {
            return false;
        }
        OreWidget current = focusedIn(scope);
        if (current == null) {
            setFocused(scope.get(0));
            return true;
        }
        Rect2f source = current.bounds();
        float sourceX = source.x() + source.width() * 0.5f;
        float sourceY = source.y() + source.height() * 0.5f;
        OreWidget best = null;
        float bestScore = Float.MAX_VALUE;
        for (OreWidget candidate : scope) {
            if (candidate == current || candidate.isQuarantined()) {
                continue;
            }
            Rect2f box = candidate.bounds();
            float dx = box.x() + box.width() * 0.5f - sourceX;
            float dy = box.y() + box.height() * 0.5f - sourceY;
            boolean aligned = switch (key) {
                case KeyCodes.LEFT -> dx < -DIRECTION_EPSILON;
                case KeyCodes.RIGHT -> dx > DIRECTION_EPSILON;
                case KeyCodes.UP -> dy < -DIRECTION_EPSILON;
                case KeyCodes.DOWN -> dy > DIRECTION_EPSILON;
                default -> false;
            };
            if (!aligned) {
                continue;
            }
            float primary = (key == KeyCodes.LEFT || key == KeyCodes.RIGHT) ? Math.abs(dx) : Math.abs(dy);
            float secondary = (key == KeyCodes.LEFT || key == KeyCodes.RIGHT) ? Math.abs(dy) : Math.abs(dx);
            float score = primary + secondary * 2f;
            if (score < bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        if (best == null) {
            return false;
        }
        setFocused(best);
        return true;
    }

    private static OreWidget focusedIn(List<OreWidget> scope) {
        for (OreWidget widget : scope) {
            if (!widget.isQuarantined() && widget.isFocused()) {
                return widget;
            }
        }
        return null;
    }

    private void setFocused(OreWidget target) {
        if (target != null && target.isQuarantined()) {
            return;
        }
        if (focused == target) {
            return;
        }
        OreWidget previous = focused;
        focused = target;
        if (previous != null && !previous.isQuarantined()) {
            try {
                previous.setFocused(false);
            } catch (Throwable throwable) {
                previous.quarantine("setFocused", throwable);
            }
        }
        if (focused != null) {
            try {
                focused.setFocused(true);
            } catch (Throwable throwable) {
                focused.quarantine("setFocused", throwable);
            }
        }
    }

    private void collectFocusables(OreWidget widget) {
        focusables.clear();
        collect(widget);
    }

    private void collect(OreWidget widget) {
        if (widget.isQuarantined()) {
            return;
        }
        try {
            if (widget.isFocusable()) {
                focusables.add(widget);
            }
        } catch (Throwable throwable) {
            widget.quarantine("isFocusable", throwable);
            return;
        }
        try {
            List<OreWidget> children = widget.children();
            for (int i = 0; i < children.size(); i++) {
                collect(children.get(i));
            }
        } catch (Throwable throwable) {
            widget.quarantine("children", throwable);
        }
    }

    private void collectFailures(OreWidget widget, List<WidgetFailure> failures) {
        if (widget instanceof OreVirtualList<?> list) {
            list.collectRowFailures(failures);
        }
        if (widget.failure() != null) {
            failures.add(widget.failure());
        }
        try {
            for (OreWidget child : widget.children()) {
                collectFailures(child, failures);
            }
        } catch (Throwable throwable) {
            if (widget.failure() == null) {
                widget.quarantine("children", throwable);
                failures.add(widget.failure());
            }
        }
    }
}