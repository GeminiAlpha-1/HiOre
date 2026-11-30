package dev.hiore.core.anim;

@FunctionalInterface
public interface Easing {
    float apply(float t);
}