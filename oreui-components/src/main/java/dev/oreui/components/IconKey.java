package dev.oreui.components;

import java.util.Objects;

public record IconKey(String id) {
    public IconKey {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("icon id must not be blank");
        }
    }

    public static IconKey of(String id) {
        return new IconKey(id);
    }
}