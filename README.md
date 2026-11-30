# HiOre (OreUI for Fabric)

Bedrock OreUI-style UI library for **Minecraft Java Edition 26.2** on Fabric. Client-only, pre-release.

## Features

- 29 controls covering atoms, forms, navigation, overlays, scrolling and game objects.
- Declarative `SceneBuilder` covering all 29 widgets with token-based styles and inline callbacks; mount with one call (`OreUiHost.mount(screen, scene)`).
- Page layout templates (`PageLayout`): Top Nav, Sidebar, Single Page and Columns — composition factories over existing widgets, not new controls.
- Variable icon grids (8/16/32) with integer-multiple upscale, nearest-neighbour downsample and per-run submission.
- Tabbed page containers with horizontal/vertical strips, icons, closable/addable tabs and scroll overflow.
- Semantic theme tokens (`ColorRole` / `Space` / `SizeToken` / `Radius` / `TypeRole` / `Motion`) with a built-in dark theme.
- Pixel-aligned rendering at GUI scale 1/2/3/Auto, plus an independent `OreGuiScale` override.
- CJK-aware text geometry, measured ink baselines and Chinese IME through a hosted vanilla `EditBox`.
- Declarative layout tree on top of vendored taffy (Flex/Block), with dirty-node recomputation.
- Per-widget fault isolation for update/layout/render/input (including hit testing)/overlay; a failing control is quarantined without stopping the frame.
- Layered overlay stack (content/popup/tooltip/toast/modal), globally unique delayed/wrapping tooltips, auto-expiring bounded toast queue, spatial keyboard navigation and Esc dismissal.
- Built-in `Minecraft Ten` and `HarmonyOS Sans` fonts with runtime hot switching.

## Requirements

| Item | Version |
| :--- | :--- |
| Minecraft Java Edition | 26.2 |
| Fabric Loader | 0.19.5 |
| Fabric API | 0.161.0+26.2 |
| Fabric Loom | 1.19.4 (`net.fabricmc.fabric-loom`) |
| Java | 25 (toolchain) |

No Yarn or Mojang mappings are used: 26.2 ships unobfuscated, so there is no `mappings` configuration.

## Modules

| Module | Role |
| :--- | :--- |
| `oreui-core` | Pure Java primitives, zero third-party dependencies |
| `oreui-layout` | taffy-java bridge, layout tree, viewport clamp |
| `oreui-theme` | Semantic tokens and built-in dark theme |
| `oreui-components` | Widgets, scene DSL, focus/overlay managers, platform interfaces |
| `oreui-adapter-262` | The only module allowed to reference Minecraft 26.2 / Fabric |
| `oreui-testmod` | Development-only showcase host |
| `oreui-consumer-test` | Compile-time consumer of the public API (CI guard) |

## Quick start

Coordinates (`publishToMavenLocal` publishes these artifacts):

```groovy
repositories {
    mavenLocal()
}

dependencies {
    implementation "dev.oreui:oreui-core:0.1.0-phase1"
    implementation "dev.oreui:oreui-layout:0.1.0-phase1"
    implementation "dev.oreui:oreui-theme:0.1.0-phase1"
    implementation "dev.oreui:oreui-components:0.1.0-phase1"
    implementation "dev.oreui:oreui-adapter-262:0.1.0-phase1"
}
```

Declare a scene and mount it onto any screen (one call, centred, input included):

```java
@Override
protected void init() {
    OreUiHost.mount(this, SceneBuilder.create(SceneSize.MEDIUM)
            .label("Hello OreUI")
            .button("Primary", ButtonVariant.PRIMARY, ControlSize.MD, this::onPrimary)
            .toggle(true)
            .slider(0.5f)
            .textField("type here")
            .build());
}
```

`SceneBuilder` exposes all 29 widgets, token-based sizing and inline callbacks; `OreScene` / `OreCanvas` remain the minimal compile-time facade for third parties that cannot reference the adapter. Business drawing beyond the stock widgets goes through `OreCustomRender` on `OreSurface` — never through `IRenderContext`.

`oreui-testmod` renders `OreComponentShowcaseScreen` (13 pages, all 29 controls, component names labelled) and `OreSceneDemoScreen` (one-call declarative mount). Run with `./gradlew :oreui-testmod:runClient`; `Esc` returns to the title screen and `F8` reopens the showcase.

## Build

Requires JDK 25. The Gradle 9.8.2 wrapper is included.

```bash
./gradlew --no-daemon --console=plain build
./gradlew --no-daemon --console=plain check
./gradlew --no-daemon --console=plain :oreui-testmod:runClient
```

## Tests

| Suite | Tests |
| :--- | :--- |
| `oreui-core` | 57 |
| `oreui-layout` | 38 (includes layout budgets, intrinsic height and min-height shrink guards) |
| `oreui-theme` | 19 |
| `oreui-components` | 123 |
| `oreui-adapter-262` | 15 |
| root (`ArchUnit`) | 27 |
| `oreui-testmod` | 1 |

## License and disclaimer

LGPL-3.0-only. See [LICENSE](LICENSE). Vendored taffy code remains under its original MIT license (see `oreui-layout/TAFFY_LICENSE.txt`). Bundled fonts are noted in [NOTICE](NOTICE).

This project is not affiliated with, endorsed by, or sponsored by Mojang Studios or Microsoft. Minecraft is a trademark of Mojang Studios. Release artifacts do not bundle Bedrock Edition assets. Local/self-use builds may reference local game resources for visual comparison; any extracted assets must be excluded from published artifacts and replaced before distribution. Release visuals are original or used under a permissive license.