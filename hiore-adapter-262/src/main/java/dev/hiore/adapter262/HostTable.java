package dev.hiore.adapter262;

import java.util.ArrayList;
import java.util.List;

/**
 * Identity-keyed registry used to keep at most one mounted host per screen. Screens do not
 * override {@code equals}/{@code hashCode}, but comparing by identity keeps the contract explicit
 * and avoids any dependency on MC types for testing.
 */
final class HostTable<K, V> {
    private final List<K> keys = new ArrayList<>();
    private final List<V> values = new ArrayList<>();

    V find(K key) {
        int index = indexOf(key);
        return index < 0 ? null : values.get(index);
    }

    V addIfAbsent(K key, V value) {
        int index = indexOf(key);
        if (index >= 0) {
            return values.get(index);
        }
        keys.add(key);
        values.add(value);
        return value;
    }

    boolean remove(K key, V value) {
        int index = indexOf(key);
        if (index < 0 || values.get(index) != value) {
            return false;
        }
        keys.remove(index);
        values.remove(index);
        return true;
    }

    List<V> snapshot() {
        return List.copyOf(values);
    }

    int size() {
        return keys.size();
    }

    private int indexOf(K key) {
        for (int i = 0; i < keys.size(); i++) {
            if (keys.get(i) == key) {
                return i;
            }
        }
        return -1;
    }
}