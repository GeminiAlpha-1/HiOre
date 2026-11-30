package dev.oreui.adapter262;

/**
 * Lifecycle state machine for a mounted {@link OreUiHost}. Fabric rebuilds every
 * {@code ScreenEvents} instance inside {@code Screen.init}, so a host must record that it is
 * waiting for the next {@code AFTER_INIT} callback before re-binding its per-screen handlers.
 */
final class HostLifecycle {
    enum Phase {
        DETACHED,
        MOUNTED,
        PENDING_REBIND
    }

    private Phase phase = Phase.DETACHED;

    void mount() {
        phase = Phase.MOUNTED;
    }

    boolean beforeInit() {
        if (phase != Phase.MOUNTED) {
            return false;
        }
        phase = Phase.PENDING_REBIND;
        return true;
    }

    boolean takeRebind() {
        if (phase != Phase.PENDING_REBIND) {
            return false;
        }
        phase = Phase.MOUNTED;
        return true;
    }

    void detach() {
        phase = Phase.DETACHED;
    }

    boolean isMounted() {
        return phase != Phase.DETACHED;
    }

    Phase phase() {
        return phase;
    }
}