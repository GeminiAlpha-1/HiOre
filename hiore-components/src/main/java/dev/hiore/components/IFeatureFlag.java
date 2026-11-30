package dev.hiore.components;

@FunctionalInterface
public interface IFeatureFlag {
    boolean isEnabled(String feature);
}