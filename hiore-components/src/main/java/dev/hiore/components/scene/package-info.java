/**
 * Declarative scene layer: a pure-Java {@code SceneModel} plus a token-based {@code SceneBuilder}
 * covering all 29 widgets. Adapters mount a model with one call; HTML/CSS (P26-3) produces the same
 * model instead of a second render path (ADR-21 / ADR-24).
 */
package dev.hiore.components.scene;