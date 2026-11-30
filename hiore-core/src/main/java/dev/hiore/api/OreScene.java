package dev.hiore.api;

/**
 * Minimal compile-time facade for third parties. Declarative construction only: no layout, update or
 * render methods, because rendering belongs to the adapter host (P26-2 / ADR-24).
 */
public interface OreScene {
    OreScene label(String text);

    OreScene button(String text, boolean primary, Runnable action);

    OreScene toggle(boolean on);

    OreScene slider(float value);

    OreScene textField(String text);

    OreScene accordion(String title, String body);

    OreScene itemSlot(int count, boolean damageable, int durability, int durabilityMax);

    OreScene itemGrid(int columns, int... counts);

    int widgetCount();
}