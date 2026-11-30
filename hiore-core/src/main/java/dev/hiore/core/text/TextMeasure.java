package dev.hiore.core.text;

@FunctionalInterface
public interface TextMeasure {
    int width(CharSequence text);
}