package dev.oreui.components;

@FunctionalInterface
public interface IWidgetFactory<T extends OreWidget> {
    T create(ComponentContext context);
}