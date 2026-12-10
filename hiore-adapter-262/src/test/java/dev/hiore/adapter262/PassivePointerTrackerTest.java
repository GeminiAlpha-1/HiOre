package dev.hiore.adapter262;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PassivePointerTrackerTest {
    @Test
    void dispatchesOnFirstFrameAndMovementOnly() {
        PassivePointerTracker tracker = new PassivePointerTracker();
        assertTrue(tracker.shouldDispatch(10f, 10f, false, false), "first frame seeds hover");
        assertFalse(tracker.shouldDispatch(10f, 10f, false, false), "idle pointer is free");
        assertTrue(tracker.shouldDispatch(11f, 10f, false, false), "movement updates hover");
        assertFalse(tracker.shouldDispatch(11f, 10f, true, false), "drag is owned by the bridge");
        assertFalse(tracker.shouldDispatch(20f, 20f, true, false));
    }

    @Test
    void releaseRefreshesHoverEvenWhenPointerDidNotMove() {
        PassivePointerTracker tracker = new PassivePointerTracker();
        assertTrue(tracker.shouldDispatch(10f, 10f, false, false));
        assertFalse(tracker.shouldDispatch(10f, 10f, false, false));
        assertTrue(tracker.shouldDispatch(10f, 10f, false, true),
                "release must re-resolve hover after a drag ended elsewhere");
        assertFalse(tracker.shouldDispatch(10f, 10f, false, false));
    }

    @Test
    void resetReSeedsTheNextFrame() {
        PassivePointerTracker tracker = new PassivePointerTracker();
        assertTrue(tracker.shouldDispatch(10f, 10f, false, false));
        tracker.reset();
        assertTrue(tracker.shouldDispatch(10f, 10f, false, false));
    }
}