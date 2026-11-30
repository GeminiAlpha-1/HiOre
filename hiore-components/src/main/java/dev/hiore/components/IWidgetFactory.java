package dev.hiore.components;

@FunctionalInterface
public interface IWidgetFactory<T extends OreWidget> {
    T create(ComponentContext context);
}