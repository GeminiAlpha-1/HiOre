package dev.hiore.adapter262;

import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.IInputSink;
import dev.hiore.components.platform.InputEvent;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.Screen;

public final class Fabric26InputBridge {
    private final IInputSink sink;
    private int guiScale;
    private boolean active = true;
    private boolean pointerDown;
    private boolean pointerRefresh;

    Fabric26InputBridge(IInputSink sink) {
        if (sink == null) {
            throw new NullPointerException("sink");
        }
        this.sink = sink;
        this.guiScale = OreGuiScale.SYNC;
    }

    /**
     * @param guiScale per-screen scale pinned by the host, or {@link OreGuiScale#SYNC} to follow the
     *                 process-wide scale (issue 3). Pointer coordinates are converted inside this
     *                 scope so hit-testing matches the host's render scale.
     */
    public Fabric26InputBridge(Screen screen, IInputSink sink, int guiScale) {
        if (sink == null) {
            throw new NullPointerException("sink");
        }
        if (screen == null) {
            throw new NullPointerException("screen");
        }
        this.sink = sink;
        this.guiScale = Math.max(OreGuiScale.SYNC, guiScale);
        ScreenMouseEvents.afterMouseClick(screen).register((s, event, handled) -> {
            if (!active) {
                return false;
            }
            pointerDown = true;
            dispatchPointer(IInputEvent.Kind.POINTER_DOWN, event.x(), event.y(),
                    event.button(), event.modifiers());
            return false;
        });
        ScreenMouseEvents.afterMouseRelease(screen).register((s, event, handled) -> {
            if (!active) {
                return false;
            }
            pointerDown = false;
            pointerRefresh = true;
            dispatchPointer(IInputEvent.Kind.POINTER_UP, event.x(), event.y(),
                    event.button(), event.modifiers());
            return false;
        });
        ScreenMouseEvents.afterMouseDrag(screen).register((s, event, deltaX, deltaY, handled) -> {
            if (!active) {
                return false;
            }
            dispatchPointer(IInputEvent.Kind.POINTER_MOVE, event.x(), event.y(),
                    event.button(), event.modifiers());
            return false;
        });
        ScreenMouseEvents.afterMouseScroll(screen).register(
                (s, mouseX, mouseY, scrollX, scrollY, handled) -> {
                    if (!active) {
                        return false;
                    }
                    dispatchPointer(IInputEvent.Kind.WHEEL, mouseX, mouseY, wheelDelta(scrollY), 0);
                    return false;
                });
        ScreenKeyboardEvents.afterKeyPress(screen).register((s, event) -> {
            if (active) {
                sink.accept(new InputEvent(IInputEvent.Kind.KEY_DOWN, 0f, 0f,
                        event.key(), event.modifiers(), '\0'));
            }
        });
        ScreenKeyboardEvents.afterKeyRelease(screen).register((s, event) -> {
            if (active) {
                sink.accept(new InputEvent(IInputEvent.Kind.KEY_UP, 0f, 0f,
                        event.key(), event.modifiers(), '\0'));
            }
        });
        ScreenKeyboardEvents.afterCharType(screen).register((s, event) -> {
            if (active) {
                sink.accept(new InputEvent(IInputEvent.Kind.CHAR_TYPED, 0f, 0f,
                        event.codepoint(), 0, event.codepoint()));
            }
        });
    }

    /**
     * Forwards a passive move synthesized by the screen host for hover updates. Goes through the
     * same scale conversion as drag moves so hit-testing stays consistent (issue 19).
     */
    void forwardPointerMove(float x, float y) {
        if (active) {
            dispatchPointer(IInputEvent.Kind.POINTER_MOVE, x, y, 0, 0);
        }
    }

    void setGuiScale(int scale) {
        this.guiScale = Math.max(OreGuiScale.SYNC, scale);
    }

    boolean isPointerDown() {
        return pointerDown;
    }

    /**
     * One-shot refresh requested after a release: hover may have been parked during the drag, so
     * the host must re-resolve it even if the pointer did not move afterwards (issue 19).
     */
    boolean consumePointerRefresh() {
        boolean refresh = pointerRefresh;
        pointerRefresh = false;
        return refresh;
    }

    private void dispatchPointer(IInputEvent.Kind kind, double x, double y, int code, int modifiers) {
        int previous = OreGuiScale.pushScope(guiScale);
        try {
            sink.accept(new InputEvent(kind, OreGuiScale.toOreX((float) x),
                    OreGuiScale.toOreY((float) y), code, modifiers, '\0'));
        } finally {
            OreGuiScale.popScope(previous);
        }
    }

    public void stop() {
        active = false;
    }

    private static int wheelDelta(double scrollY) {
        int delta = (int) Math.round(scrollY);
        if (delta == 0 && scrollY != 0.0) {
            delta = scrollY > 0.0 ? 1 : -1;
        }
        return delta;
    }

    public boolean isActive() {
        return active;
    }
}