# ColorKids 🖍️ — a coloring & drawing app for kids

A simple, friendly Android app where kids can **draw on a blank canvas**, **color
pre-drawn pages**, and **save their art locally on the phone** (no internet,
no permissions, no accounts).

## The three sections

1. **🎨 Free Drawing** — a blank canvas. Kids draw whatever they like with
   finger painting: 24 bright colors, 3 brush sizes, an eraser, undo, and clear.
2. **🖼️ Coloring Pages** — a separate gallery of 12 pre-drawn line-art pages
   (Butterfly, Fish, House, Flower, Sun, Cat, Bird, Car, Boat, Star, Tree,
   Balloon). Tapping a page opens it as a coloring canvas — the line art is a
   locked background layer, so kids can only color over it, not redraw it.
3. **⭐ My Art** — every drawing saved with 💾 lives here, stored in the app's
   private local storage. Tap a picture to view it fullscreen, press **↗** to
   export a copy to the phone's photo gallery (MediaStore), or **🗑** to delete.

## How it works (for developers)

- Pure Kotlin + Android Views (no XML layouts, no Compose) — the whole UI is
  built in code, same style as the FlashKids/SmartSprout app.
- `CanvasView` keeps two layers: the optional line-art background (rendered
  from vector drawables) and an off-screen ARGB paint bitmap for strokes.
  The eraser uses `PorterDuff.CLEAR` on the off-screen layer so it reveals the
  line art underneath.
- Coloring pages are hand-built **vector drawables** in
  `app/src/main/res/drawable/page_*.xml` (400×400 viewport, black outlines,
  white fills). To add a new page: drop in a new `page_<name>.xml` and add a
  `Page("Name", R.drawable.page_<name>)` entry to the `pages` list in
  `ColoringPagesActivity.kt`.
- Saved art: PNG files in the app-private `artworks` directory
  (`getDir("artworks", MODE_PRIVATE)`). Export to the system gallery uses
  `MediaStore.Images`, so no storage permission is required.
- minSdk 24 (Android 7.0+), targetSdk 34.

## Build

Requires JDK 17 and the Android SDK (platform 34) — both already present under
`~/android-dev` on this machine:

```
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`
A copy is kept at the workspace root as `ColorKids-debug.apk`.

## Install

The debug APK is already installed on the connected phone. To install manually:
copy `ColorKids-debug.apk` to any Android 7.0+ phone and tap it (allow
"install unknown apps" if asked).