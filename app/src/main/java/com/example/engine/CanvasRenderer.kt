package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.AssetRepository
import com.example.model.BackgroundMode
import com.example.model.CanvasDocument
import com.example.model.CanvasEffects
import com.example.model.CanvasLayer
import com.example.model.GradientSpec
import com.example.model.GradientType
import com.example.model.LayerType
import com.example.model.ShapeKind
import com.example.model.TextAlignMode
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class LayerBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

class CanvasRenderer(private val assets: AssetRepository) {

    private val chromaCache = ConcurrentHashMap<String, Bitmap>()

    fun renderDocument(
        doc: CanvasDocument,
        targetWidth: Int = doc.width,
        targetHeight: Int = doc.height,
        forExport: Boolean = false
    ): Bitmap {
        val safeW = targetWidth.coerceIn(64, 4096)
        val safeH = targetHeight.coerceIn(64, 4096)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawDocument(
            canvas = canvas,
            doc = doc,
            destRect = RectF(0f, 0f, safeW.toFloat(), safeH.toFloat()),
            forExport = forExport,
            showGrid = false,
            selectedLayerId = null
        )
        return bitmap
    }

    fun renderSelectedLayersToBitmap(doc: CanvasDocument, layerIds: Set<String>): Pair<Bitmap, RectF>? {
        val layers = doc.layers.filter { it.id in layerIds && !it.hidden }
        if (layers.isEmpty()) return null
        val bmp = Bitmap.createBitmap(doc.width.coerceIn(64, 1440), doc.height.coerceIn(64, 1440), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val scaleX = bmp.width.toFloat() / doc.width
        val scaleY = bmp.height.toFloat() / doc.height
        canvas.save()
        canvas.scale(scaleX, scaleY)
        for (layer in layers) {
            drawLayer(canvas, layer, doc.width.toFloat(), doc.height.toFloat())
        }
        canvas.restore()
        return bmp to RectF(0f, 0f, doc.width.toFloat(), doc.height.toFloat())
    }

    fun drawDocument(
        canvas: Canvas,
        doc: CanvasDocument,
        destRect: RectF,
        forExport: Boolean,
        showGrid: Boolean,
        selectedLayerId: String?
    ) {
        val cw = destRect.width()
        val ch = destRect.height()
        if (cw <= 0f || ch <= 0f) return

        canvas.save()
        canvas.translate(destRect.left, destRect.top)
        canvas.clipRect(0f, 0f, cw, ch)

        val needsColorFilter = doc.effects.brightness != 0f ||
            doc.effects.contrast != 0f ||
            doc.effects.hue != 0f ||
            doc.effects.saturation != 0f

        val layerPaint = if (needsColorFilter) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = buildColorMatrixFilter(doc.effects)
            }
        } else null

        val saveCount = if (layerPaint != null) {
            canvas.saveLayer(0f, 0f, cw, ch, layerPaint)
        } else {
            canvas.save()
        }

        // Apply canvas-level effect rotation
        if (doc.effects.rotation % 360 != 0) {
            canvas.rotate(doc.effects.rotation.toFloat(), cw / 2f, ch / 2f)
        }

        // 1. Background
        drawBackground(canvas, doc, cw, ch, forExport)

        // 2. Layers
        for (layer in doc.layers) {
            if (!layer.hidden) {
                drawLayer(canvas, layer, cw, ch)
            }
        }

        // 3. Global Effects (Vignette, Noise, Stripes)
        drawEffectsOverlays(canvas, doc.effects, cw, ch)

        canvas.restoreToCount(saveCount)

        // 4. Editor overlays (never exported)
        if (!forExport) {
            if (showGrid) {
                drawGrid(canvas, cw, ch)
            }
            if (selectedLayerId != null) {
                val sel = doc.layers.firstOrNull { it.id == selectedLayerId && !it.hidden }
                if (sel != null) {
                    drawSelectionBox(canvas, sel, cw, ch)
                }
            }
        }

        canvas.restore()
    }

    private fun drawBackground(canvas: Canvas, doc: CanvasDocument, w: Float, h: Float, forExport: Boolean) {
        val bg = doc.background
        when (bg.mode) {
            BackgroundMode.TRANSPARENT -> {
                if (!forExport) {
                    val cell = (min(w, h) / 20f).coerceIn(14f, 36f)
                    val pLight = Paint().apply { color = 0xFF2A3242.toInt() }
                    val pDark = Paint().apply { color = 0xFF1E2430.toInt() }
                    canvas.drawRect(0f, 0f, w, h, pDark)
                    var row = 0
                    var y = 0f
                    while (y < h) {
                        var col = row % 2
                        var x = 0f
                        while (x < w) {
                            if (col % 2 == 0) {
                                canvas.drawRect(x, y, x + cell, y + cell, pLight)
                            }
                            x += cell
                            col++
                        }
                        y += cell
                        row++
                    }
                }
            }
            BackgroundMode.SOLID -> {
                val p = Paint().apply { color = bg.solidColor.toInt() }
                canvas.drawRect(0f, 0f, w, h, p)
            }
            BackgroundMode.GRADIENT -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = buildShader(bg.gradient, RectF(0f, 0f, w, h))
                }
                canvas.drawRect(0f, 0f, w, h, p)
            }
            BackgroundMode.IMAGE_ASSET -> {
                val bmp = bg.assetPath?.let { assets.loadBitmapFromAsset(it, 1440) }
                if (bmp != null) drawCenterCrop(canvas, bmp, w, h)
                else canvas.drawColor(0xFF152036.toInt())
            }
            BackgroundMode.IMAGE_FILE -> {
                val bmp = bg.filePath?.let { assets.loadBitmapFromFile(it, 1440) }
                if (bmp != null) drawCenterCrop(canvas, bmp, w, h)
                else canvas.drawColor(0xFF152036.toInt())
            }
        }
    }

    private fun drawCenterCrop(canvas: Canvas, bmp: Bitmap, dstW: Float, dstH: Float) {
        val srcW = bmp.width.toFloat()
        val srcH = bmp.height.toFloat()
        val scale = max(dstW / srcW, dstH / srcH)
        val dx = (dstW - srcW * scale) / 2f
        val dy = (dstH - srcH * scale) / 2f
        val m = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        canvas.drawBitmap(bmp, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    }

    private fun drawEffectsOverlays(canvas: Canvas, fx: CanvasEffects, w: Float, h: Float) {
        if (fx.stripesEnabled && fx.stripesAlpha > 0f) {
            val stripeBmp = assets.loadBitmapFromAsset("effects/stripe.png", 512)
            if (stripeBmp != null) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = (fx.stripesAlpha * 255).toInt().coerceIn(0, 255)
                    shader = BitmapShader(stripeBmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                }
                canvas.drawRect(0f, 0f, w, h, p)
            }
        }
        if (fx.noiseEnabled && fx.noiseAlpha > 0f) {
            val noiseBmp = assets.loadBitmapFromAsset("effects/noise.png", 512)
            if (noiseBmp != null) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = (fx.noiseAlpha * 255).toInt().coerceIn(0, 255)
                    shader = BitmapShader(noiseBmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                }
                canvas.drawRect(0f, 0f, w, h, p)
            }
        }
        if (fx.vignetteEnabled && fx.vignetteAlpha > 0f) {
            val radius = max(w, h) * 0.72f
            val baseColor = fx.vignetteColor.toInt() and 0x00FFFFFF
            val edgeAlpha = (fx.vignetteAlpha * 255).toInt().coerceIn(0, 255)
            val edgeColor = (edgeAlpha shl 24) or baseColor
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f, h / 2f, radius,
                    intArrayOf(baseColor, baseColor, edgeColor),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, p)
        }
    }

    private fun drawGrid(canvas: Canvas, w: Float, h: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x55FFFFFF
            strokeWidth = 1.5f
        }
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xAAFFC107.toInt()
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
        }
        val divisions = 6
        for (i in 1 until divisions) {
            val x = w * i / divisions
            val y = h * i / divisions
            val p = if (i == divisions / 2) centerPaint else paint
            canvas.drawLine(x, 0f, x, h, p)
            canvas.drawLine(0f, y, w, y, p)
        }
    }

    fun measureLayerBounds(layer: CanvasLayer, canvasW: Float, canvasH: Float): LayerBounds {
        val refScale = canvasW / 1080f
        return when (layer.type) {
            LayerType.TEXT -> {
                val paint = createTextPaint(layer, refScale)
                val lines = layer.text.ifEmpty { " " }.split("\n")
                var maxLineW = 0f
                for (line in lines) {
                    maxLineW = max(maxLineW, paint.measureText(line))
                }
                val fm = paint.fontMetrics
                val singleH = (fm.descent - fm.ascent) * layer.lineSpacing
                val padX = layer.paddingHorizontal * refScale + (if (layer.textBgEnabled) layer.textBgPadding * refScale else 0f)
                val padY = if (layer.textBgEnabled) layer.textBgPadding * refScale else 12f * refScale
                val totalW = (maxLineW + padX * 2f).coerceAtLeast(80f * refScale)
                val totalH = (singleH * lines.size + padY * 2f).coerceAtLeast(60f * refScale)
                LayerBounds(-totalW / 2f, -totalH / 2f, totalW / 2f, totalH / 2f)
            }
            LayerType.SHAPE -> {
                val hw = (layer.shapeWidth * refScale) / 2f
                val hh = (layer.shapeHeight * refScale) / 2f
                LayerBounds(-hw, -hh, hw, hh)
            }
            LayerType.IMAGE, LayerType.STICKER -> {
                val hw = (layer.imageWidth * refScale) / 2f
                val hh = (layer.imageHeight * refScale) / 2f
                LayerBounds(-hw, -hh, hw, hh)
            }
            LayerType.DRAW -> {
                val hw = canvasW * 0.42f
                val hh = canvasH * 0.42f
                LayerBounds(-hw, -hh, hw, hh)
            }
        }
    }

    fun hitTest(doc: CanvasDocument, canvasX: Float, canvasY: Float, cw: Float, ch: Float): CanvasLayer? {
        // Test from top-most layer downwards
        for (layer in doc.layers.asReversed()) {
            if (layer.hidden || layer.locked) continue
            val cx = layer.x * cw
            val cy = layer.y * ch
            val dx = canvasX - cx
            val dy = canvasY - cy
            val rad = (-layer.rotation * PI / 180.0)
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            val localX = (dx * cosA - dy * sinA) / layer.scale.coerceAtLeast(0.1f)
            val localY = (dx * sinA + dy * cosA) / layer.scale.coerceAtLeast(0.1f)
            val b = measureLayerBounds(layer, cw, ch)
            val pad = 18f * (cw / 1080f)
            if (localX >= b.left - pad && localX <= b.right + pad &&
                localY >= b.top - pad && localY <= b.bottom + pad
            ) {
                return layer
            }
        }
        return null
    }

    private fun drawSelectionBox(canvas: Canvas, layer: CanvasLayer, cw: Float, ch: Float) {
        val b = measureLayerBounds(layer, cw, ch)
        val cx = layer.x * cw
        val cy = layer.y * ch
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotation)
        canvas.scale(layer.scale, layer.scale)

        val borderColor = if (layer.locked) 0xFFEF5350.toInt() else 0xFFFFC107.toInt()
        val strokeW = (2.5f / layer.scale.coerceAtLeast(0.2f)).coerceAtLeast(1.5f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            this.strokeWidth = strokeW
            pathEffect = DashPathEffect(floatArrayOf(10f / layer.scale, 6f / layer.scale), 0f)
        }
        val pad = 6f / layer.scale.coerceAtLeast(0.25f)
        val rect = RectF(b.left - pad, b.top - pad, b.right + pad, b.bottom + pad)
        canvas.drawRect(rect, borderPaint)

        // Corner handles
        val handleR = (8f / layer.scale.coerceAtLeast(0.35f)).coerceIn(4f, 18f)
        val handleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.FILL
        }
        val handleBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0A0E17.toInt()
            style = Paint.Style.STROKE
            this.strokeWidth = strokeW * 0.8f
        }
        val corners = listOf(
            rect.left to rect.top,
            rect.right to rect.top,
            rect.left to rect.bottom,
            rect.right to rect.bottom
        )
        for ((hx, hy) in corners) {
            canvas.drawCircle(hx, hy, handleR, handleFill)
            canvas.drawCircle(hx, hy, handleR, handleBorder)
        }
        canvas.restore()
    }

    private fun drawLayer(canvas: Canvas, layer: CanvasLayer, cw: Float, ch: Float) {
        val refScale = cw / 1080f
        val cx = layer.x * cw
        val cy = layer.y * ch

        val alphaInt = (layer.opacity * 255).toInt().coerceIn(0, 255)
        val layerAlphaPaint = if (alphaInt < 255) Paint().apply { alpha = alphaInt } else null

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotation)

        // 3D perspective tilt via android.graphics.Camera
        if (layer.rotateX != 0f || layer.rotateY != 0f) {
            val camera = Camera()
            val matrix = Matrix()
            camera.save()
            camera.rotateX(layer.rotateX)
            camera.rotateY(layer.rotateY)
            camera.getMatrix(matrix)
            camera.restore()
            canvas.concat(matrix)
        }

        val sx = layer.scale * (if (layer.flipH) -1f else 1f)
        val sy = layer.scale * (if (layer.flipV) -1f else 1f)
        canvas.scale(sx, sy)

        val saveLayer = if (layerAlphaPaint != null) {
            val b = measureLayerBounds(layer, cw, ch)
            val margin = 120f * refScale
            canvas.saveLayer(b.left - margin, b.top - margin, b.right + margin, b.bottom + margin, layerAlphaPaint)
        } else {
            canvas.save()
        }

        when (layer.type) {
            LayerType.TEXT -> drawTextLayer(canvas, layer, refScale)
            LayerType.SHAPE -> drawShapeLayer(canvas, layer, refScale)
            LayerType.IMAGE, LayerType.STICKER -> drawImageLayer(canvas, layer, refScale)
            LayerType.DRAW -> drawFreehandLayer(canvas, layer, cw, ch)
        }

        canvas.restoreToCount(saveLayer)
        canvas.restore()
    }

    private fun createTextPaint(layer: CanvasLayer, refScale: Float): Paint {
        val baseTypeface = assets.getTypeface(layer.fontId)
        val style = when {
            layer.isBold && layer.isItalic -> Typeface.BOLD_ITALIC
            layer.isBold -> Typeface.BOLD
            layer.isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = Typeface.create(baseTypeface, style)
            textSize = (layer.textSize * refScale).coerceAtLeast(8f)
            isUnderlineText = layer.isUnderline
            isStrikeThruText = layer.isStrikethrough
            letterSpacing = layer.letterSpacing
            textAlign = when (layer.textAlign) {
                TextAlignMode.LEFT -> Paint.Align.LEFT
                TextAlignMode.CENTER -> Paint.Align.CENTER
                TextAlignMode.RIGHT -> Paint.Align.RIGHT
            }
        }
    }

    private fun drawTextLayer(canvas: Canvas, layer: CanvasLayer, refScale: Float) {
        val paint = createTextPaint(layer, refScale)
        val lines = layer.text.ifEmpty { " " }.split("\n")
        val fm = paint.fontMetrics
        val lineH = (fm.descent - fm.ascent) * layer.lineSpacing
        val maxLineW = lines.maxOfOrNull { paint.measureText(it) } ?: 0f
        val totalH = lineH * lines.size
        val startY = -totalH / 2f - fm.ascent

        val bounds = RectF(
            -maxLineW / 2f - layer.paddingHorizontal * refScale,
            -totalH / 2f,
            maxLineW / 2f + layer.paddingHorizontal * refScale,
            totalH / 2f
        )

        // Optional text background pill
        if (layer.textBgEnabled) {
            val pad = layer.textBgPadding * refScale
            val bgRect = RectF(bounds.left - pad, bounds.top - pad, bounds.right + pad, bounds.bottom + pad)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = layer.textBgColor.toInt()
                style = Paint.Style.FILL
            }
            val r = layer.textBgRadius * refScale
            canvas.drawRoundRect(bgRect, r, r, bgPaint)
        }

        // Curved text path mode (single-line / joined)
        if (abs(layer.curveDegrees) >= 4f) {
            drawCurvedText(canvas, layer, paint, refScale)
            return
        }

        fun drawLinesWithPaint(p: Paint, dx: Float = 0f, dy: Float = 0f) {
            for (i in lines.indices) {
                val tx = when (layer.textAlign) {
                    TextAlignMode.LEFT -> -maxLineW / 2f
                    TextAlignMode.CENTER -> 0f
                    TextAlignMode.RIGHT -> maxLineW / 2f
                } + dx
                val ty = startY + i * lineH + dy
                canvas.drawText(lines[i], tx, ty, p)
            }
        }

        // Reflection underneath
        if (layer.reflectionEnabled) {
            canvas.save()
            val offset = layer.reflectionOffset * refScale
            canvas.translate(0f, totalH + offset)
            canvas.scale(1f, -0.78f)
            val reflPaint = Paint(paint).apply {
                color = layer.color.toInt()
                alpha = 90
                shader = LinearGradient(
                    0f, -totalH / 2f, 0f, totalH / 2f,
                    intArrayOf(0x00FFFFFF, (layer.color.toInt() and 0x00FFFFFF) or 0x77000000),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            drawLinesWithPaint(reflPaint)
            canvas.restore()
        }

        // Outer shadow / glow
        if (layer.shadow.enabled) {
            val shPaint = Paint(paint).apply {
                color = layer.shadow.color.toInt()
                style = Paint.Style.FILL
                val r = (layer.shadow.radius * refScale).coerceAtLeast(0.5f)
                maskFilter = BlurMaskFilter(r, BlurMaskFilter.Blur.NORMAL)
            }
            val ox = if (layer.shadow.outerGlow) 0f else layer.shadow.offsetX * refScale
            val oy = if (layer.shadow.outerGlow) 0f else layer.shadow.offsetY * refScale
            drawLinesWithPaint(shPaint, ox, oy)
            if (layer.shadow.outerGlow) {
                drawLinesWithPaint(shPaint, 0f, 0f)
            }
        }

        // 3D Extrusion depth stack
        if (layer.threeD.enabled && layer.threeD.depth > 0) {
            val depthPaint = Paint(paint).apply {
                color = layer.threeD.color.toInt()
                style = Paint.Style.FILL
            }
            val steps = layer.threeD.depth.coerceIn(1, 36)
            val stepScale = 1.6f * refScale
            for (s in steps downTo 1) {
                val dx = s * layer.threeD.angleX * stepScale
                val dy = s * layer.threeD.angleY * stepScale
                drawLinesWithPaint(depthPaint, dx, dy)
            }
        }

        // Stroke behind fill
        if (layer.stroke.enabled && layer.stroke.width > 0f) {
            val stPaint = Paint(paint).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.stroke.width * 2f * refScale
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                color = layer.stroke.color.toInt()
            }
            drawLinesWithPaint(stPaint)
        }

        // Primary Fill (solid or gradient)
        val fillPaint = Paint(paint).apply {
            style = Paint.Style.FILL
            if (layer.useGradient) {
                shader = buildShader(layer.gradient, bounds)
            } else {
                color = layer.color.toInt()
            }
        }
        drawLinesWithPaint(fillPaint)

        // Subtle inner shadow / emboss bevel highlight
        if (layer.embossEnabled) {
            val rad = Math.toRadians(layer.embossLightAngle.toDouble())
            val dx = (cos(rad) * 2.2f * refScale).toFloat()
            val dy = (sin(rad) * 2.2f * refScale).toFloat()
            val highlightPaint = Paint(paint).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.8f * refScale
                color = 0x55FFFFFF
            }
            drawLinesWithPaint(highlightPaint, -dx, -dy)
        } else if (layer.innerShadowEnabled) {
            val innerPaint = Paint(paint).apply {
                style = Paint.Style.STROKE
                strokeWidth = (layer.innerShadowRadius * 0.4f * refScale).coerceAtLeast(1f)
                color = layer.innerShadowColor.toInt()
                alpha = 110
                maskFilter = BlurMaskFilter((layer.innerShadowRadius * 0.5f * refScale).coerceAtLeast(1f), BlurMaskFilter.Blur.INNER)
            }
            drawLinesWithPaint(innerPaint)
        }
    }

    private fun drawCurvedText(canvas: Canvas, layer: CanvasLayer, basePaint: Paint, refScale: Float) {
        val text = layer.text.replace("\n", " ")
        val textW = basePaint.measureText(text).coerceAtLeast(40f * refScale)
        val sweep = layer.curveDegrees.coerceIn(-350f, 350f)
        val absSweepRad = Math.toRadians(abs(sweep).toDouble()).toFloat().coerceAtLeast(0.15f)
        val radius = (textW / absSweepRad).coerceIn(60f * refScale, 2000f * refScale)

        val path = Path()
        val rect = if (sweep > 0) {
            RectF(-radius, -radius, radius, radius)
        } else {
            RectF(-radius, -radius, radius, radius)
        }
        val startAngle = if (sweep > 0) -90f - sweep / 2f else 90f - sweep / 2f
        path.addArc(rect, startAngle, sweep)

        val yShift = if (sweep > 0) radius * 0.65f else -radius * 0.65f
        canvas.save()
        canvas.translate(0f, yShift)

        if (layer.shadow.enabled) {
            val sp = Paint(basePaint).apply {
                color = layer.shadow.color.toInt()
                maskFilter = BlurMaskFilter((layer.shadow.radius * refScale).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawTextOnPath(text, path, layer.shadow.offsetX * refScale, layer.shadow.offsetY * refScale, sp)
        }

        if (layer.stroke.enabled) {
            val st = Paint(basePaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.stroke.width * 2f * refScale
                strokeJoin = Paint.Join.ROUND
                color = layer.stroke.color.toInt()
            }
            canvas.drawTextOnPath(text, path, 0f, 0f, st)
        }

        val fp = Paint(basePaint).apply {
            style = Paint.Style.FILL
            if (layer.useGradient) shader = buildShader(layer.gradient, rect)
            else color = layer.color.toInt()
        }
        canvas.drawTextOnPath(text, path, 0f, 0f, fp)
        canvas.restore()
    }

    private fun drawShapeLayer(canvas: Canvas, layer: CanvasLayer, refScale: Float) {
        val w = layer.shapeWidth * refScale
        val h = layer.shapeHeight * refScale
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)
        val path = buildShapePath(layer.shapeKind, rect, layer.shapeCornerRadius * refScale)

        if (layer.shadow.enabled) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = layer.shadow.color.toInt()
                style = Paint.Style.FILL
                maskFilter = BlurMaskFilter((layer.shadow.radius * refScale).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.save()
            canvas.translate(layer.shadow.offsetX * refScale, layer.shadow.offsetY * refScale)
            canvas.drawPath(path, sp)
            canvas.restore()
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            if (layer.useGradient) shader = buildShader(layer.gradient, rect)
            else color = layer.color.toInt()
        }
        canvas.drawPath(path, fillPaint)

        if (layer.stroke.enabled && layer.stroke.width > 0f) {
            val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.stroke.width * refScale
                strokeJoin = Paint.Join.ROUND
                color = layer.stroke.color.toInt()
            }
            canvas.drawPath(path, st)
        }
    }

    private fun buildShapePath(kind: ShapeKind, rect: RectF, radius: Float): Path {
        val p = Path()
        val w = rect.width()
        val h = rect.height()
        val cx = rect.centerX()
        val cy = rect.centerY()
        when (kind) {
            ShapeKind.RECTANGLE -> p.addRect(rect, Path.Direction.CW)
            ShapeKind.ROUNDED_RECT -> p.addRoundRect(rect, radius, radius, Path.Direction.CW)
            ShapeKind.CIRCLE -> {
                val r = min(w, h) / 2f
                p.addCircle(cx, cy, r, Path.Direction.CW)
            }
            ShapeKind.OVAL -> p.addOval(rect, Path.Direction.CW)
            ShapeKind.TRIANGLE -> {
                p.moveTo(cx, rect.top)
                p.lineTo(rect.right, rect.bottom)
                p.lineTo(rect.left, rect.bottom)
                p.close()
            }
            ShapeKind.DIAMOND -> {
                p.moveTo(cx, rect.top)
                p.lineTo(rect.right, cy)
                p.lineTo(cx, rect.bottom)
                p.lineTo(rect.left, cy)
                p.close()
            }
            ShapeKind.HEXAGON -> {
                val rx = w / 2f
                val ry = h / 2f
                for (i in 0 until 6) {
                    val angle = Math.toRadians((60 * i - 30).toDouble())
                    val px = cx + (rx * cos(angle)).toFloat()
                    val py = cy + (ry * sin(angle)).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
            }
            ShapeKind.STAR -> {
                val outerR = min(w, h) / 2f
                val innerR = outerR * 0.45f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outerR else innerR
                    val angle = Math.toRadians((36 * i - 90).toDouble())
                    val px = cx + (r * cos(angle)).toFloat()
                    val py = cy + (r * sin(angle)).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
            }
            ShapeKind.HEART -> {
                p.moveTo(cx, rect.bottom - h * 0.08f)
                p.cubicTo(rect.left - w * 0.05f, cy + h * 0.1f, rect.left + w * 0.02f, rect.top + h * 0.02f, cx, rect.top + h * 0.30f)
                p.cubicTo(rect.right - w * 0.02f, rect.top + h * 0.02f, rect.right + w * 0.05f, cy + h * 0.1f, cx, rect.bottom - h * 0.08f)
                p.close()
            }
            ShapeKind.ARROW -> {
                val shaftH = h * 0.38f
                val headStart = rect.left + w * 0.56f
                p.moveTo(rect.left, cy - shaftH / 2f)
                p.lineTo(headStart, cy - shaftH / 2f)
                p.lineTo(headStart, rect.top)
                p.lineTo(rect.right, cy)
                p.lineTo(headStart, rect.bottom)
                p.lineTo(headStart, cy + shaftH / 2f)
                p.lineTo(rect.left, cy + shaftH / 2f)
                p.close()
            }
            ShapeKind.SPEECH_BUBBLE -> {
                val body = RectF(rect.left, rect.top, rect.right, rect.bottom - h * 0.22f)
                val rr = min(body.width(), body.height()) * 0.22f
                p.addRoundRect(body, rr, rr, Path.Direction.CW)
                val tail = Path().apply {
                    moveTo(cx - w * 0.14f, body.bottom - 2f)
                    lineTo(cx - w * 0.22f, rect.bottom)
                    lineTo(cx + w * 0.04f, body.bottom - 2f)
                    close()
                }
                p.op(tail, Path.Op.UNION)
            }
        }
        return p
    }

    private fun drawImageLayer(canvas: Canvas, layer: CanvasLayer, refScale: Float) {
        val rawBmp = when {
            layer.assetPath != null -> assets.loadBitmapFromAsset(layer.assetPath, 1024)
            layer.filePath != null -> assets.loadBitmapFromFile(layer.filePath, 1024)
            else -> null
        } ?: return

        val bmp = if (layer.eraseColorEnabled) {
            applyEraseColor(rawBmp, layer.id, layer.eraseColorTarget.toInt(), layer.eraseColorTolerance)
        } else rawBmp

        val w = layer.imageWidth * refScale
        val h = layer.imageHeight * refScale
        val dst = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            if (layer.tintEnabled) {
                colorFilter = PorterDuffColorFilter(layer.tintColor.toInt(), PorterDuff.Mode.SRC_ATOP)
            }
        }

        if (layer.shadow.enabled) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = PorterDuffColorFilter(layer.shadow.color.toInt(), PorterDuff.Mode.SRC_IN)
                maskFilter = BlurMaskFilter((layer.shadow.radius * refScale).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.save()
            canvas.translate(layer.shadow.offsetX * refScale, layer.shadow.offsetY * refScale)
            canvas.drawBitmap(bmp, null, dst, sp)
            canvas.restore()
        }

        if (layer.cropCircle) {
            val clipPath = Path().apply { addOval(dst, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(bmp, null, dst, paint)
            canvas.restore()
            if (layer.stroke.enabled) {
                val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = layer.stroke.width * refScale
                    color = layer.stroke.color.toInt()
                }
                canvas.drawOval(dst, st)
            }
        } else {
            canvas.drawBitmap(bmp, null, dst, paint)
            if (layer.stroke.enabled) {
                val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = layer.stroke.width * refScale
                    color = layer.stroke.color.toInt()
                }
                canvas.drawRect(dst, st)
            }
        }
    }

    private fun applyEraseColor(src: Bitmap, layerId: String, target: Int, tolerance: Float): Bitmap {
        val tolKey = (tolerance * 100).toInt()
        val key = "$layerId:$target:$tolKey:${src.width}x${src.height}"
        chromaCache[key]?.takeIf { !it.isRecycled }?.let { return it }

        val work = src.copy(Bitmap.Config.ARGB_8888, true)
        val w = work.width
        val h = work.height
        val pixels = IntArray(w * h)
        work.getPixels(pixels, 0, w, 0, 0, w, h)
        val tr = (target shr 16) and 0xFF
        val tg = (target shr 8) and 0xFF
        val tb = target and 0xFF
        val maxDist = (tolerance * 441.67f).coerceAtLeast(10f)
        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a == 0) continue
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val dr = r - tr
            val dg = g - tg
            val db = b - tb
            val dist = kotlin.math.sqrt((dr * dr + dg * dg + db * db).toFloat())
            if (dist < maxDist) {
                pixels[i] = 0
            }
        }
        work.setPixels(pixels, 0, w, 0, 0, w, h)
        if (chromaCache.size > 12) chromaCache.clear()
        chromaCache[key] = work
        return work
    }

    private fun drawFreehandLayer(canvas: Canvas, layer: CanvasLayer, cw: Float, ch: Float) {
        if (layer.strokes.isEmpty()) return
        val save = canvas.saveLayer(-cw, -ch, cw, ch, null)
        for (s in layer.strokes) {
            if (s.points.size < 2) continue
            val path = Path().apply {
                moveTo((s.points[0].x - 0.5f) * cw, (s.points[0].y - 0.5f) * ch)
                for (i in 1 until s.points.size) {
                    val prev = s.points[i - 1]
                    val curr = s.points[i]
                    val mx = ((prev.x + curr.x) / 2f - 0.5f) * cw
                    val my = ((prev.y + curr.y) / 2f - 0.5f) * ch
                    quadTo((prev.x - 0.5f) * cw, (prev.y - 0.5f) * ch, mx, my)
                }
                val last = s.points.last()
                lineTo((last.x - 0.5f) * cw, (last.y - 0.5f) * ch)
                if (s.fillInside) close()
            }
            val refScale = cw / 1080f
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = s.strokeWidth * refScale
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                style = if (s.fillInside && !s.isEraser) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
                if (s.isEraser) {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                } else {
                    color = s.color.toInt()
                    if (s.dashed) {
                        pathEffect = DashPathEffect(floatArrayOf(22f * refScale, 16f * refScale), 0f)
                    }
                    if (s.neon) {
                        maskFilter = BlurMaskFilter((s.strokeWidth * 1.1f * refScale).coerceAtLeast(2f), BlurMaskFilter.Blur.SOLID)
                    }
                }
            }
            canvas.drawPath(path, p)
        }
        canvas.restoreToCount(save)
    }

    private fun buildShader(spec: GradientSpec, rect: RectF): Shader {
        val c1 = spec.startColor.toInt()
        val c2 = spec.endColor.toInt()
        return when (spec.type) {
            GradientType.LINEAR_HORIZONTAL -> LinearGradient(
                rect.left, rect.centerY(), rect.right, rect.centerY(),
                c1, c2, Shader.TileMode.CLAMP
            )
            GradientType.LINEAR_VERTICAL -> LinearGradient(
                rect.centerX(), rect.top, rect.centerX(), rect.bottom,
                c1, c2, Shader.TileMode.CLAMP
            )
            GradientType.DIAGONAL -> LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                c1, c2, Shader.TileMode.CLAMP
            )
            GradientType.RADIAL -> RadialGradient(
                rect.centerX(), rect.centerY(),
                max(rect.width(), rect.height()) * 0.65f,
                c1, c2, Shader.TileMode.CLAMP
            )
        }
    }

    private fun buildColorMatrixFilter(fx: CanvasEffects): ColorMatrixColorFilter {
        val cm = ColorMatrix()

        // Saturation
        if (fx.saturation != 0f) {
            val sat = (1f + fx.saturation / 100f).coerceIn(0f, 3f)
            val satMatrix = ColorMatrix().apply { setSaturation(sat) }
            cm.postConcat(satMatrix)
        }

        // Contrast + Brightness
        if (fx.contrast != 0f || fx.brightness != 0f) {
            val c = (1f + fx.contrast / 100f).coerceIn(0.2f, 3f)
            val t = (-0.5f * c + 0.5f) * 255f + fx.brightness * 1.6f
            val bc = ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            cm.postConcat(bc)
        }

        // Hue rotation
        if (fx.hue != 0f) {
            val angle = fx.hue * Math.PI.toFloat() / 180f
            val cosV = cos(angle)
            val sinV = sin(angle)
            val lumR = 0.213f
            val lumG = 0.715f
            val lumB = 0.072f
            val hueMat = ColorMatrix(
                floatArrayOf(
                    lumR + cosV * (1 - lumR) + sinV * (-lumR), lumG + cosV * (-lumG) + sinV * (-lumG), lumB + cosV * (-lumB) + sinV * (1 - lumB), 0f, 0f,
                    lumR + cosV * (-lumR) + sinV * 0.143f, lumG + cosV * (1 - lumG) + sinV * 0.140f, lumB + cosV * (-lumB) + sinV * (-0.283f), 0f, 0f,
                    lumR + cosV * (-lumR) + sinV * (-(1 - lumR)), lumG + cosV * (-lumG) + sinV * lumG, lumB + cosV * (1 - lumB) + sinV * lumB, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            cm.postConcat(hueMat)
        }

        return ColorMatrixColorFilter(cm)
    }
}
