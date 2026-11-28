# CraftType Studio (Native Kotlin + Jetpack Compose)

A clean-room, full-featured Android text-on-image, poster, and graphics studio built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Room**, and **kotlinx.serialization**.

## Features
- **Interactive Canvas:** Drag layers, tap to select, double-tap text to edit, 3×3 grid overlay, and multiple aspect ratios (`1:1`, `16:9`, `9:16`, `4:5`, `3:2`).
- **Text Studio:** Custom font styles, size, color swatches, gradient fills, stroke outline, drop shadow, alignment, rotation, and opacity.
- **Elements & Drawing:** Vector shapes (rectangle, rounded rect, circle, triangle, star, heart, arrow), built-in stickers, gallery photo import, and freehand brush drawing.
- **Backgrounds & Effects:** Solid colors, gradients, transparent PNG canvas, gallery background, plus Vignette, Noise, Stripes, Brightness, Contrast, and Saturation.
- **Layers & History:** Reorder layers, toggle visibility/lock, duplicate, delete, and 40-step Undo/Redo.
- **Local Projects & Export:** Save/reopen projects in Room + export high-res `PNG` / `JPEG` (1x, 1.5x, 2x) to `Pictures/CraftTypeStudio`.

## Build with GitHub Actions
1. Create a GitHub repository and push the contents of `CraftTypeStudio/`.
2. Open the **Actions** tab in GitHub — `Android CI Build` will run automatically on push (or trigger it manually via `workflow_dispatch`).
3. Download the compiled `CraftTypeStudio-debug-apk` from the workflow run artifacts.
