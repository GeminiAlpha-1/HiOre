package dev.hiore.components;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Extension-point registry for experimental widgets. Core widgets keep typed public constructors;
 * feature gates are keyed by name so a whole experiment can be switched off (P26-4).
 */
public final class ComponentRegistry {
    private final Map<WidgetKey<?>, Entry<?>> entries = new LinkedHashMap<>();
    private IFeatureFlag featureFlags = feature -> true;

    public ComponentRegistry setFeatureFlags(IFeatureFlag featureFlags) {
        if (featureFlags == null) {
            throw new NullPointerException("featureFlags");
        }
        this.featureFlags = featureFlags;
        return this;
    }

    public <T extends OreWidget> ComponentRegistry register(WidgetKey<T> key, IWidgetFactory<T> factory) {
        return register(key, null, factory);
    }

    public <T extends OreWidget> ComponentRegistry register(WidgetKey<T> key, String feature,
                                                           IWidgetFactory<T> factory) {
        if (key == null) {
            throw new NullPointerException("key");
        }
        if (factory == null) {
            throw new NullPointerException("factory");
        }
        entries.put(key, new Entry<>(factory, feature));
        return this;
    }

    public <T extends OreWidget> T create(WidgetKey<T> key, ComponentContext context) {
        if (key == null) {
            throw new NullPointerException("key");
        }
        if (context == null) {
            throw new NullPointerException("context");
        }
        Entry<T> entry = entry(key);
        if (entry == null) {
            throw new IllegalArgumentException("unknown widget key: " + key);
        }
        if (entry.feature() != null && !featureFlags.isEnabled(entry.feature())) {
            return null;
        }
        return entry.factory().create(context);
    }

    public boolean contains(WidgetKey<?> key) {
        return entries.containsKey(key);
    }

    public Set<WidgetKey<?>> keys() {
        return Set.copyOf(entries.keySet());
    }

    @SuppressWarnings("unchecked")
    private <T extends OreWidget> Entry<T> entry(WidgetKey<T> key) {
        return (Entry<T>) entries.get(key);
    }

    private record Entry<T extends OreWidget>(IWidgetFactory<T> factory, String feature) {
    }
}