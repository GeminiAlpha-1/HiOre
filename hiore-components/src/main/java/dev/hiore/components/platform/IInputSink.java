package dev.hiore.components.platform;

@FunctionalInterface
public interface IInputSink {
    void accept(IInputEvent event);

    /** Return true to consume before the surrounding screen processes the event. */
    @FunctionalInterface
    interface Routing extends IInputSink {
        boolean dispatch(IInputEvent event);

        @Override
        default void accept(IInputEvent event) {
            dispatch(event);
        }
    }
}