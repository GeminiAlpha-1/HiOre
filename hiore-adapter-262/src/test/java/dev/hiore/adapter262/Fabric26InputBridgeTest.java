package dev.hiore.adapter262;

import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.IInputSink;
import dev.hiore.components.platform.InputEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Fabric26InputBridgeTest {
    @Test
    void onlyConsumedEventsBlockTheScreen() {
        var key = new InputEvent(IInputEvent.Kind.KEY_DOWN, 0, 0, 1, 0, 0);
        var character = new InputEvent(IInputEvent.Kind.CHAR_TYPED, 0, 0, 0, 0, '你');
        Fabric26InputBridge bridge = new Fabric26InputBridge(
                (IInputSink.Routing) event -> event.kind() == IInputEvent.Kind.KEY_DOWN);
        assertFalse(bridge.allow(key));
        assertTrue(bridge.allow(character));
        bridge.stop();
        assertTrue(bridge.allow(key));
    }

    @Test
    void capturedPressKeepsDragAndReleaseOutOfTheHost() {
        var bridge = new Fabric26InputBridge(
                (IInputSink.Routing) event -> event.kind() == IInputEvent.Kind.POINTER_DOWN);
        var move = new InputEvent(IInputEvent.Kind.POINTER_MOVE, 0, 0, 0, 0, 0);
        assertFalse(bridge.allow(new InputEvent(IInputEvent.Kind.POINTER_DOWN, 0, 0, 0, 0, 0)));
        assertFalse(bridge.allow(move));
        assertFalse(bridge.allow(new InputEvent(IInputEvent.Kind.POINTER_UP, 0, 0, 0, 0, 0)));
        assertTrue(bridge.allow(move));
    }

    @Test
    void stopDisablesForwarding() {
        Fabric26InputBridge bridge = new Fabric26InputBridge(event -> {
        });
        assertTrue(bridge.isActive());
        bridge.stop();
        assertFalse(bridge.isActive());
    }
}