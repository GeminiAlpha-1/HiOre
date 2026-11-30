package dev.hiore.components.platform;

public interface IScreenHost {
    void attach();

    void detach();

    boolean isAttached();
}