package dev.hiore.components;

public interface VirtualRowFactory<T> {
    OreWidget create(ComponentContext context, T value);
}