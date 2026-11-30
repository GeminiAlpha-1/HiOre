package dev.hiore.components.platform;

@FunctionalInterface
public interface IInputSink {
    void accept(IInputEvent event);
}