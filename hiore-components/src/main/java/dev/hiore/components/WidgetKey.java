package dev.hiore.components;

/**
 * Type-safe registry key. Extension and experimental widgets are registered by key; core widgets
 * keep their public typed constructors and do not need the registry (P26-4).
 */
public final class WidgetKey<T extends OreWidget> {
    private final String id;

    private WidgetKey(String id) {
        this.id = id;
    }

    public static <T extends OreWidget> WidgetKey<T> of(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        return new WidgetKey<>(id);
    }

    public String id() {
        return id;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof WidgetKey<?> key && id.equals(key.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "WidgetKey[" + id + "]";
    }
}