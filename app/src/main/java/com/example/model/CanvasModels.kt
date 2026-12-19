package com.example.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class StudioTab {
    PRESETS,
    TEXT,
    OBJECTS,
    BACKGROUND,
    EFFECTS
}

@Serializable
enum class GradientType {
    LINEAR_HORIZONTAL,
    LINEAR_VERTICAL,
    DIAGONAL,
    RADIAL
}

@Serializable
data class GradientSpec(
    val type: GradientType = GradientType.DIAGONAL,
    val startColor: Long = 0xFF041C32,
    val endColor: Long = 0xFF0B3B66,
    val angle: Float = 135f
)

@Serializable
enum class BackgroundMode {
    SOLID,
    GRADIENT,
    TRANSPARENT,
    IMAGE_ASSET,
    IMAGE_FILE
}

@Serializable
data class CanvasBackground(
    val mode: BackgroundMode = BackgroundMode.GRADIENT,
    val solidColor: Long = 0xFF152036,
    val gradient: GradientSpec = GradientSpec(
        type = GradientType.DIAGONAL,
        startColor = 0xFF041E42,
        endColor = 0xFF000C1F
    ),
    val assetPath: String? = null,
    val filePath: String? = null
)

@Serializable
data class CanvasEffects(
    val rotation: Int = 0, // 0, 90, 180, 270
    val vignetteEnabled: Boolean = false,
    val vignetteColor: Long = 0xFF000000,
    val vignetteAlpha: Float = 0.6f,
    val noiseEnabled: Boolean = false,
    val noiseAlpha: Float = 0.22f,
    val stripesEnabled: Boolean = false,
    val stripesAlpha: Float = 0.16f,
    val brightness: Float = 0f,     // -100..100
    val contrast: Float = 0f,       // -100..100
    val hue: Float = 0f,            // -180..180
    val saturation: Float = 0f      // -100..100
)

@Serializable
enum class TextAlignMode {
    LEFT, CENTER, RIGHT
}

@Serializable
enum class ShapeKind {
    RECTANGLE,
    ROUNDED_RECT,
    CIRCLE,
    OVAL,
    TRIANGLE,
    STAR,
    DIAMOND,
    HEART,
    HEXAGON,
    ARROW,
    SPEECH_BUBBLE
}

@Serializable
data class DrawPoint(val x: Float, val y: Float)

@Serializable
data class DrawStroke(
    val points: List<DrawPoint>,
    val color: Long = 0xFFFFFFFF,
    val strokeWidth: Float = 10f,
    val dashed: Boolean = false,
    val neon: Boolean = false,
    val fillInside: Boolean = false,
    val isEraser: Boolean = false
)

@Serializable
enum class LayerType {
    TEXT,
    SHAPE,
    IMAGE,
    STICKER,
    DRAW
}

@Serializable
data class ShadowSpec(
    val enabled: Boolean = false,
    val color: Long = 0xCC000000,
    val radius: Float = 14f,
    val offsetX: Float = 4f,
    val offsetY: Float = 6f,
    val outerGlow: Boolean = false
)

@Serializable
data class StrokeSpec(
    val enabled: Boolean = false,
    val color: Long = 0xFF000000,
    val width: Float = 6f
)

@Serializable
data class ThreeDSpec(
    val enabled: Boolean = false,
    val depth: Int = 14,
    val color: Long = 0xFF0A2444,
    val angleX: Float = 0.45f,
    val angleY: Float = 0.55f
)

@Serializable
data class CanvasLayer(
    val id: String = UUID.randomUUID().toString(),
    val type: LayerType,
    val label: String,
    // Normalized position relative to canvas dimensions (0f..1f, 0.5 = center)
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val rotateX: Float = 0f, // 3D tilt X degrees
    val rotateY: Float = 0f, // 3D tilt Y degrees
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val opacity: Float = 1f,
    val hidden: Boolean = false,
    val locked: Boolean = false,

    // Common styling
    val color: Long = 0xFFFFFFFF,
    val useGradient: Boolean = false,
    val gradient: GradientSpec = GradientSpec(
        type = GradientType.LINEAR_VERTICAL,
        startColor = 0xFFFFE066,
        endColor = 0xFFFF8C00
    ),
    val stroke: StrokeSpec = StrokeSpec(),
    val shadow: ShadowSpec = ShadowSpec(),
    val innerShadowEnabled: Boolean = false,
    val innerShadowColor: Long = 0xFF000000,
    val innerShadowRadius: Float = 8f,
    val embossEnabled: Boolean = false,
    val embossLightAngle: Float = 135f,
    val threeD: ThreeDSpec = ThreeDSpec(),
    val reflectionEnabled: Boolean = false,
    val reflectionOffset: Float = 12f,

    // TEXT properties
    val text: String = "New Text",
    val textSize: Float = 72f, // Base size relative to 1080px canvas width
    val fontId: String = "system:space_grotesk",
    val isBold: Boolean = true,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isStrikethrough: Boolean = false,
    val textAlign: TextAlignMode = TextAlignMode.CENTER,
    val letterSpacing: Float = 0f, // -0.1..0.5
    val lineSpacing: Float = 1.15f,
    val paddingHorizontal: Float = 16f,
    val curveDegrees: Float = 0f, // -180..180
    val textBgEnabled: Boolean = false,
    val textBgColor: Long = 0xCC007DE3,
    val textBgRadius: Float = 16f,
    val textBgPadding: Float = 18f,

    // SHAPE properties
    val shapeKind: ShapeKind = ShapeKind.ROUNDED_RECT,
    val shapeWidth: Float = 260f,
    val shapeHeight: Float = 260f,
    val shapeCornerRadius: Float = 28f,

    // IMAGE / STICKER properties
    val assetPath: String? = null,
    val filePath: String? = null,
    val imageWidth: Float = 320f,
    val imageHeight: Float = 320f,
    val eraseColorEnabled: Boolean = false,
    val eraseColorTarget: Long = 0xFFFFFFFF,
    val eraseColorTolerance: Float = 0.25f,
    val tintEnabled: Boolean = false,
    val tintColor: Long = 0xFFFFC107,
    val cropCircle: Boolean = false,

    // DRAW properties
    val strokes: List<DrawStroke> = emptyList()
)

@Serializable
data class CanvasDocument(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled Design",
    val width: Int = 1080,
    val height: Int = 1080,
    val background: CanvasBackground = CanvasBackground(),
    val effects: CanvasEffects = CanvasEffects(),
    val layers: List<CanvasLayer> = listOf(
        CanvasLayer(
            type = LayerType.TEXT,
            label = "New Text",
            text = "New Text",
            textSize = 96f,
            color = 0xFFFFFFFF,
            fontId = "system:space_grotesk",
            isBold = true,
            shadow = ShadowSpec(enabled = true, color = 0xAA000000, radius = 16f, offsetX = 0f, offsetY = 8f)
        )
    ),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class SavedProjectMeta(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val updatedAt: Long,
    val thumbnailPath: String? = null
)

data class AspectRatioPreset(
    val label: String,
    val width: Int,
    val height: Int,
    val ratioLabel: String
)

object AspectPresets {
    val all = listOf(
        AspectRatioPreset("Square", 1080, 1080, "1:1"),
        AspectRatioPreset("Profile Picture", 1080, 1080, "1:1"),
        AspectRatioPreset("Instagram Post", 1080, 1350, "4:5"),
        AspectRatioPreset("Story / Reel", 1080, 1920, "9:16"),
        AspectRatioPreset("YouTube Thumbnail", 1280, 720, "16:9"),
        AspectRatioPreset("YouTube Banner", 2560, 1440, "16:9"),
        AspectRatioPreset("Facebook Cover", 851, 315, "2.7:1"),
        AspectRatioPreset("Twitter Header", 1500, 500, "3:1"),
        AspectRatioPreset("A4 Portrait", 1240, 1754, "A4"),
        AspectRatioPreset("A4 Landscape", 1754, 1240, "A4")
    )
}

class PaletteSwatches {
    val solids = listOf(
        0xFFFFFFFF, 0xFF000000, 0xFFE53935, 0xFFD81B60,
        0xFF8E24AA, 0xFF5E35B1, 0xFF3949AB, 0xFF1E88E5,
        0xFF007DE3, 0xFF00ACC1, 0xFF00897B, 0xFF43A047,
        0xFF8BC34A, 0xFFC0CA33, 0xFFFFEB3B, 0xFFFFC107,
        0xFFFF9800, 0xFFFF5722, 0xFF6D4C41, 0xFF607D8B,
        0xFF0D1526, 0xFF1E293B, 0xFF334155, 0xFFCBD5E1
    )

    val gradients = listOf(
        GradientSpec(GradientType.DIAGONAL, 0xFF041E42, 0xFF000C1F),
        GradientSpec(GradientType.LINEAR_HORIZONTAL, 0xFF007DE3, 0xFF00C6FF),
        GradientSpec(GradientType.DIAGONAL, 0xFFFF512F, 0xFFDD2476),
        GradientSpec(GradientType.DIAGONAL, 0xFF7F00FF, 0xFFE100FF),
        GradientSpec(GradientType.DIAGONAL, 0xFF11998E, 0xFF38EF7D),
        GradientSpec(GradientType.LINEAR_VERTICAL, 0xFFFFE066, 0xFFFF8C00),
        GradientSpec(GradientType.DIAGONAL, 0xFF232526, 0xFF414345),
        GradientSpec(GradientType.RADIAL, 0xFF1D4E89, 0xFF071321),
        GradientSpec(GradientType.DIAGONAL, 0xFFFC466B, 0xFF3F5EFB),
        GradientSpec(GradientType.DIAGONAL, 0xFF0F2027, 0xFF2C5364)
    )
}

object StudioPalettes {
    val swatches = PaletteSwatches()
}

data class FontItem(
    val id: String,
    val displayName: String,
    val category: String,
    val assetPath: String? = null,
    val filePath: String? = null
)

data class QuoteItem(
    val text: String,
    val category: String,
    val language: String
)

data class StickerItem(
    val id: String,
    val name: String,
    val category: String,
    val assetPath: String
)

data class PresetTemplate(
    val id: String,
    val name: String,
    val thumbAssetPath: String?,
    val width: Int,
    val height: Int,
    val background: CanvasBackground,
    val sampleText: String = "New Text",
    val textColor: Long = 0xFFFFFFFF,
    val is3D: Boolean = false
)

data class TextStylePreset(
    val id: String,
    val name: String,
    val color: Long,
    val useGradient: Boolean = false,
    val gradient: GradientSpec = GradientSpec(),
    val stroke: StrokeSpec = StrokeSpec(),
    val shadow: ShadowSpec = ShadowSpec(),
    val threeD: ThreeDSpec = ThreeDSpec(),
    val emboss: Boolean = false,
    val bgEnabled: Boolean = false,
    val bgColor: Long = 0xCC007DE3,
    val reflection: Boolean = false,
    val fontId: String = "system:space_grotesk"
)

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    PNG("PNG", "png", "image/png"),
    JPG("JPG", "jpg", "image/jpeg"),
    SVG("SVG", "svg", "image/svg+xml"),
    PDF("PDF", "pdf", "application/pdf")
}

@Serializable
data class StudioSettings(
    val defaultExportFormat: ExportFormat = ExportFormat.PNG,
    val defaultExportQuality: ExportQuality = ExportQuality.DEFAULT,
    val showGridByDefault: Boolean = false,
    val snapToCenterEnabled: Boolean = true,
    val autosaveEnabled: Boolean = true,
    val defaultCanvasWidth: Int = 1080,
    val defaultCanvasHeight: Int = 1080
)

enum class ExportQuality(val label: String, val scaleFactor: Float, val jpgQuality: Int) {
    LOW("Low", 0.5f, 70),
    MEDIUM("Medium", 0.75f, 82),
    DEFAULT("Default", 1.0f, 92),
    HIGH("High", 1.25f, 95),
    VERY_HIGH("Very High", 1.5f, 98),
    ULTRA("Ultra", 2.0f, 100)
}

enum class DrawToolMode {
    PEN,
    ERASER
}
