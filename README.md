# PixelLab (Android / Jetpack Compose)

A native Kotlin and Jetpack Compose rewrite of PixelLab, rebuilt with Material 3, edge-to-edge layout, adaptive phone/tablet support, and zero ad SDK dependencies.

## Features Ported
- **Multi-Layer Interactive Canvas**: Drag, pinch-to-scale, rotate, tap to select, double-tap text to edit, snap-to-center guides, and configurable grid overlay.
- **Typography & 3D Text**: Edit text, uppercase/lowercase, bold/italic/underline/strikethrough, alignment, letter & line spacing, curved text paths, text background pills, stroke outlines, shadows/outer glow, emboss, 3D extrusion depth, 3D perspective tilt, and vertical reflection.
- **Fonts & Styles**: Bundled English, Signature, Bangla, and Arabic fonts extracted from the original project plus Space Grotesk, Plus Jakarta Sans, JetBrains Mono, system fonts, and custom `.ttf`/`.otf` import.
- **Elements & Drawing**: 11 vector shapes, bundled stickers/pro stickers/emojis, zero-permission Photo Picker image import, chroma-key background color eraser, circle crop, color tint, and freehand drawing (pen, eraser, dashed, neon glow).
- **Backgrounds & Effects**: Solid colors, custom Gradient Maker (linear H/V, diagonal, radial), transparent checkerboard preview & PNG alpha export, bundled textures, gallery backgrounds, preset aspect ratios, rotation, vignette, noise, stripes, brightness, contrast, hue, and saturation.
- **Layers Manager**: Reorder layers, toggle visibility and lock state, delete, and multi-select layer merge.
- **Quotes Browser**: Searchable multi-language quotes (English, Bangla, Islamic, মাত্রালতা) with favorites and one-tap canvas insertion.
- **Projects & Export**: Local project save/load/delete with thumbnails and autosave recovery, high-resolution PNG/JPG export to Gallery (`MediaStore`), and sharing via `FileProvider`.

## Project Notes
- Original ad SDK integrations (AppLovin, Smaato, AdMob, MoPub) and legacy XML/AppCompat code were omitted.
- Camera capture uses the Photo Picker (`PickVisualMedia`) to avoid unnecessary runtime permissions.
