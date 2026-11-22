package dev.oreui.components.platform;

public interface ITextSource {
    String resolve(IText text);

    /**
     * Text generation (language, font or resource set). Widgets re-resolve cached lines when it
     * changes; the platform implementation owns the value (P30-12).
     */
    default int generation() {
        return 0;
    }
}