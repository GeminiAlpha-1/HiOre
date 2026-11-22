package dev.oreui.core.fixture;

public final class SystemTimeLeak {
    private SystemTimeLeak() {
    }

    public static long now() {
        return System.nanoTime();
    }

    public static long wallClock() {
        return System.currentTimeMillis();
    }
}