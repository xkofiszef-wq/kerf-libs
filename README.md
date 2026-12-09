# Kerf Libs

Client-side GUI library for Fabric mods. It gives mod menus a flexbox-style layout, ready-made themes, easing animations, context menus and a set of flat widgets. It is the library behind [Kerf Client](https://github.com/xkofiszef-wq/aio-pvp).

## Requirements

- Minecraft 1.21.11, 26.1.2, 26.2, 26.3 or 26.4. Each version has its own jar.
- Fabric Loader 0.15 or newer. Fabric API is not needed.
- Java 21 for Minecraft 1.21.11, Java 25 for 26.x.

Players only need it when a mod asks for it. Kerf Client already carries it inside its own jar.

## Using it in your mod

Download the jar for your Minecraft version from [Releases](https://github.com/xkofiszef-wq/kerf-libs/releases), put it in `libs/` and add it to your build:

```groovy
dependencies {
    // 1.21.11 (remapped Loom):
    modImplementation files('libs/kerf-libs-1.0.0+1.21.11.jar')
    include files('libs/kerf-libs-1.0.0+1.21.11.jar')   // optional: ship it inside your jar
    // 26.x: implementation / include with the matching jar
}
```

Add `"kerf_libs": ">=1.0.0"` to `depends` in your `fabric.mod.json`.

A window is a tree of nodes. Build it in `init()`, lay it out, and render it:

```java
Node root = Panel.of(Surface.WINDOW, Stack.column(6,
        Label.line(font, "Settings", Theme.TEXT),
        Label.paragraph(font, "Long text wraps to the width of the window.", Theme.TEXT_3).h(Node.CONTENT),
        Grid.of(3, 4, cardA, cardB, cardC),
        Stack.row(6, Leaf.widget(cancelButton).h(20), Leaf.widget(saveButton).h(20))
)).padding(Insets.all(10));

int h = root.heightFor(width);
root.layout(x, y, width, h);
// in render: root.render(context);
```

`src/gametest/java/pl/kerf/libs/test/DemoScreen.java` is a complete example screen.

### Hooks

The library has no mixins. A mod that uses it can plug in:

- `KerfLibs.translator`: translate labels, buttons and tooltips.
- `KerfLibs.drawScale`: the extra scale of the screen being drawn, if your menu is scaled above the GUI scale.
- `Widgets.windowPainter`: draw windows your own way.
- `Intro.frameStart/afterBackground/frameEnd` and `Inspector.render/reset`: call them from your screen (or a Screen mixin) to get the open animation and the layout inspector.

## Building

The project uses [Stonecutter](https://stonecutter.kikugie.dev/) for all Minecraft versions from one source tree, with Mojang mappings.

```
./gradlew build                          # jars of every version in versions/<mc>/build/libs
./gradlew :26.4:runClientGameTest        # client gametest of one version
./gradlew "stonecutterSwitchTo26.2"      # switch the source in src/ to another version
```

Releases: bump `mod_version` in `gradle.properties`, write `changelog/<version>.md` and push a tag `v<version>`.

## License

[PolyForm Noncommercial 1.0.0](LICENSE). Copyright (c) 2026 Kerfuss_.
