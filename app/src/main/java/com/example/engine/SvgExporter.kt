package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.util.Base64
import com.example.data.AssetRepository
import com.example.model.BackgroundMode
import com.example.model.CanvasDocument
import com.example.model.CanvasLayer
import com.example.model.GradientSpec
import com.example.model.GradientType
import com.example.model.LayerType
import com.example.model.ShapeKind
import com.example.model.TextAlignMode
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object SvgExporter {

    fun generateSvg(doc: CanvasDocument, assets: AssetRepository, width: Int = doc.width, height: Int = doc.height): String {
        val w = width.coerceIn(64, 4096)
        val h = height.coerceIn(64, 4096)
        val refScale = w.toFloat() / 1080f

        val defs = StringBuilder()
        val body = StringBuilder()
        var defIdCounter = 0
        fun nextId(prefix: String): String = "${prefix}_${++defIdCounter}"

        // Global rotation wrapper
        val hasCanvasRot = doc.effects.rotation % 360 != 0
        if (hasCanvasRot) {
            body.append("""<g transform="rotate(${doc.effects.rotation} ${fmt(w / 2f)} ${fmt(h / 2f)})">""").append('\n')
        }

        // 1. Background
        val bg = doc.background
        when (bg.mode) {
            BackgroundMode.TRANSPARENT -> Unit
            BackgroundMode.SOLID -> {
                body.append(
                    """  <rect x="0" y="0" width="$w" height="$h" fill="${hex(bg.solidColor)}" fill-opacity="${fmt(alpha(bg.solidColor))}" />"""
                ).append('\n')
            }
            BackgroundMode.GRADIENT -> {
                val gid = nextId("bg_grad")
                defs.append(buildGradientDef(gid, bg.gradient)).append('\n')
                body.append("""  <rect x="0" y="0" width="$w" height="$h" fill="url(#$gid)" />""").append('\n')
            }
            BackgroundMode.IMAGE_ASSET -> {
                val bmp = bg.assetPath?.let { assets.loadBitmapFromAsset(it, 1440) }
                if (bmp != null) {
                    val dataUri = bitmapToDataUri(bmp)
                    body.append(
                        """  <image x="0" y="0" width="$w" height="$h" preserveAspectRatio="xMidYMid slice" href="$dataUri" />"""
                    ).append('\n')
                }
            }
            BackgroundMode.IMAGE_FILE -> {
                val bmp = bg.filePath?.let { assets.loadBitmapFromFile(it, 1440) }
                if (bmp != null) {
                    val dataUri = bitmapToDataUri(bmp)
                    body.append(
                        """  <image x="0" y="0" width="$w" height="$h" preserveAspectRatio="xMidYMid slice" href="$dataUri" />"""
                    ).append('\n')
                }
            }
        }

        // 2. Layers
        for (layer in doc.layers) {
            if (layer.hidden) continue
            val cx = layer.x * w
            val cy = layer.y * h
            val sx = layer.scale * (if (layer.flipH) -1f else 1f)
            val sy = layer.scale * (if (layer.flipV) -1f else 1f)
            val transform = "translate(${fmt(cx)} ${fmt(cy)}) rotate(${fmt(layer.rotation)}) scale(${fmt(sx)} ${fmt(sy)})"

            body.append("""  <g transform="$transform" opacity="${fmt(layer.opacity)}">""").append('\n')
            when (layer.type) {
                LayerType.TEXT -> appendTextLayerSvg(layer, refScale, defs, body, ::nextId)
                LayerType.SHAPE -> appendShapeLayerSvg(layer, refScale, defs, body, ::nextId)
                LayerType.IMAGE, LayerType.STICKER -> appendImageLayerSvg(layer, refScale, assets, defs, body, ::nextId)
                LayerType.DRAW -> appendDrawLayerSvg(layer, w.toFloat(), h.toFloat(), refScale, body)
            }
            body.append("  </g>\n")
        }

        // 3. Vignette overlay if enabled
        if (doc.effects.vignetteEnabled && doc.effects.vignetteAlpha > 0f) {
            val vid = nextId("vignette")
            val vc = hex(doc.effects.vignetteColor)
            val va = fmt(doc.effects.vignetteAlpha.coerceIn(0f, 1f))
            defs.append(
                """    <radialGradient id="$vid" cx="50%" cy="50%" r="72%">
      <stop offset="0%" stop-color="$vc" stop-opacity="0" />
      <stop offset="45%" stop-color="$vc" stop-opacity="0" />
      <stop offset="100%" stop-color="$vc" stop-opacity="$va" />
    </radialGradient>
"""
            )
            body.append("""  <rect x="0" y="0" width="$w" height="$h" fill="url(#$vid)" />""").append('\n')
        }

        if (hasCanvasRot) {
            body.append("</g>\n")
        }

        return buildString {
            append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
            append("""<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="$w" height="$h" viewBox="0 0 $w $h">""").append('\n')
            if (defs.isNotEmpty()) {
                append("  <defs>\n")
                append(defs)
                append("  </defs>\n")
            }
            append(body)
            append("</svg>\n")
        }
    }

    private fun appendTextLayerSvg(
        layer: CanvasLayer,
        refScale: Float,
        defs: StringBuilder,
        body: StringBuilder,
        nextId: (String) -> String
    ) {
        val fontSize = (layer.textSize * refScale).coerceAtLeast(8f)
        val lines = layer.text.ifEmpty { " " }.split("\n")
        val lineH = fontSize * layer.lineSpacing
        val totalH = lineH * lines.size
        val fontWeight = if (layer.isBold) "bold" else "normal"
        val fontStyle = if (layer.isItalic) "italic" else "normal"
        val textAnchor = when (layer.textAlign) {
            TextAlignMode.LEFT -> "start"
            TextAlignMode.CENTER -> "middle"
            TextAlignMode.RIGHT -> "end"
        }
        val decoration = buildList {
            if (layer.isUnderline) add("underline")
            if (layer.isStrikethrough) add("line-through")
        }.joinToString(" ").ifEmpty { "none" }
        val letterSpace = fontSize * layer.letterSpacing

        val fillAttr = if (layer.useGradient) {
            val gid = nextId("txt_grad")
            defs.append(buildGradientDef(gid, layer.gradient)).append('\n')
            "url(#$gid)"
        } else {
            hex(layer.color)
        }

        val fontFamily = when {
            layer.fontId.contains("mono", true) -> "monospace"
            layer.fontId.contains("serif", true) -> "Georgia, serif"
            else -> "sans-serif"
        }

        // Shadow filter
        val filterAttr = if (layer.shadow.enabled) {
            val fid = nextId("txt_shadow")
            val std = fmt((layer.shadow.radius * refScale * 0.45f).coerceAtLeast(0.5f))
            val ox = if (layer.shadow.outerGlow) "0" else fmt(layer.shadow.offsetX * refScale)
            val oy = if (layer.shadow.outerGlow) "0" else fmt(layer.shadow.offsetY * refScale)
            val sc = hex(layer.shadow.color)
            val sa = fmt(alpha(layer.shadow.color))
            defs.append(
                """    <filter id="$fid" x="-40%" y="-40%" width="180%" height="180%">
      <feDropShadow dx="$ox" dy="$oy" stdDeviation="$std" flood-color="$sc" flood-opacity="$sa" />
    </filter>
"""
            )
            """ filter="url(#$fid)""""
        } else ""

        // Background pill approximation
        if (layer.textBgEnabled) {
            val estMaxChars = lines.maxOfOrNull { it.length } ?: 1
            val estW = (estMaxChars * fontSize * 0.62f) + (layer.paddingHorizontal + layer.textBgPadding) * 2f * refScale
            val estH = totalH + layer.textBgPadding * 2f * refScale
            val rr = layer.textBgRadius * refScale
            body.append(
                """    <rect x="${fmt(-estW / 2f)}" y="${fmt(-estH / 2f)}" width="${fmt(estW)}" height="${fmt(estH)}" rx="${fmt(rr)}" ry="${fmt(rr)}" fill="${hex(layer.textBgColor)}" fill-opacity="${fmt(alpha(layer.textBgColor))}" />"""
            ).append('\n')
        }

        // Curved text path mode
        if (abs(layer.curveDegrees) >= 4f) {
            val cleanText = escapeXml(layer.text.replace("\n", " "))
            val estW = (cleanText.length * fontSize * 0.58f).coerceAtLeast(40f * refScale)
            val sweep = layer.curveDegrees.coerceIn(-350f, 350f)
            val sweepRad = Math.toRadians(abs(sweep).toDouble()).toFloat().coerceAtLeast(0.2f)
            val radius = (estW / sweepRad).coerceIn(60f * refScale, 2000f * refScale)
            val pid = nextId("curve_path")
            val d = if (sweep > 0) {
                "M ${fmt(-radius)},${fmt(radius * 0.35f)} A ${fmt(radius)},${fmt(radius)} 0 0,1 ${fmt(radius)},${fmt(radius * 0.35f)}"
            } else {
                "M ${fmt(-radius)},${fmt(-radius * 0.35f)} A ${fmt(radius)},${fmt(radius)} 0 0,0 ${fmt(radius)},${fmt(-radius * 0.35f)}"
            }
            defs.append("""    <path id="$pid" d="$d" fill="none" />""").append('\n')
            val strokeAttr = if (layer.stroke.enabled && layer.stroke.width > 0f) {
                """ stroke="${hex(layer.stroke.color)}" stroke-width="${fmt(layer.stroke.width * 2f * refScale)}" stroke-linejoin="round" paint-order="stroke fill""""
            } else ""
            body.append(
                """    <text font-family="$fontFamily" font-size="${fmt(fontSize)}" font-weight="$fontWeight" font-style="$fontStyle" text-decoration="$decoration" letter-spacing="${fmt(letterSpace)}" fill="$fillAttr"$strokeAttr$filterAttr>""" +
                    """<textPath href="#$pid" startOffset="50%" text-anchor="middle">$cleanText</textPath></text>"""
            ).append('\n')
            return
        }

        val startY = -totalH / 2f + fontSize * 0.82f
        val strokeAttr = if (layer.stroke.enabled && layer.stroke.width > 0f) {
            """ stroke="${hex(layer.stroke.color)}" stroke-width="${fmt(layer.stroke.width * 2f * refScale)}" stroke-linejoin="round" paint-order="stroke fill""""
        } else ""

        // 3D extrusion stack
        if (layer.threeD.enabled && layer.threeD.depth > 0) {
            val steps = layer.threeD.depth.coerceIn(1, 24)
            val stepScale = 1.6f * refScale
            val c3d = hex(layer.threeD.color)
            for (s in steps downTo 1) {
                val dx = s * layer.threeD.angleX * stepScale
                val dy = s * layer.threeD.angleY * stepScale
                body.append(
                    """    <text font-family="$fontFamily" font-size="${fmt(fontSize)}" font-weight="$fontWeight" font-style="$fontStyle" letter-spacing="${fmt(letterSpace)}" text-anchor="$textAnchor" fill="$c3d">"""
                )
                lines.forEachIndexed { idx, line ->
                    val y = startY + idx * lineH + dy
                    body.append("""<tspan x="${fmt(dx)}" y="${fmt(y)}">${escapeXml(line)}</tspan>""")
                }
                body.append("</text>\n")
            }
        }

        // Main text element
        body.append(
            """    <text font-family="$fontFamily" font-size="${fmt(fontSize)}" font-weight="$fontWeight" font-style="$fontStyle" text-decoration="$decoration" letter-spacing="${fmt(letterSpace)}" text-anchor="$textAnchor" fill="$fillAttr"$strokeAttr$filterAttr>"""
        )
        lines.forEachIndexed { idx, line ->
            val y = startY + idx * lineH
            body.append("""<tspan x="0" y="${fmt(y)}">${escapeXml(line)}</tspan>""")
        }
        body.append("</text>\n")
    }

    private fun appendShapeLayerSvg(
        layer: CanvasLayer,
        refScale: Float,
        defs: StringBuilder,
        body: StringBuilder,
        nextId: (String) -> String
    ) {
        val w = layer.shapeWidth * refScale
        val h = layer.shapeHeight * refScale
        val left = -w / 2f
        val top = -h / 2f
        val fillAttr = if (layer.useGradient) {
            val gid = nextId("shape_grad")
            defs.append(buildGradientDef(gid, layer.gradient)).append('\n')
            "url(#$gid)"
        } else {
            hex(layer.color)
        }
        val strokeAttr = if (layer.stroke.enabled && layer.stroke.width > 0f) {
            """ stroke="${hex(layer.stroke.color)}" stroke-width="${fmt(layer.stroke.width * refScale)}" stroke-linejoin="round""""
        } else ""

        val filterAttr = if (layer.shadow.enabled) {
            val fid = nextId("sh_shadow")
            defs.append(
                """    <filter id="$fid" x="-30%" y="-30%" width="160%" height="160%">
      <feDropShadow dx="${fmt(layer.shadow.offsetX * refScale)}" dy="${fmt(layer.shadow.offsetY * refScale)}" stdDeviation="${fmt((layer.shadow.radius * refScale * 0.45f).coerceAtLeast(0.5f))}" flood-color="${hex(layer.shadow.color)}" flood-opacity="${fmt(alpha(layer.shadow.color))}" />
    </filter>
"""
            )
            """ filter="url(#$fid)""""
        } else ""

        val elem = when (layer.shapeKind) {
            ShapeKind.RECTANGLE -> """<rect x="${fmt(left)}" y="${fmt(top)}" width="${fmt(w)}" height="${fmt(h)}" fill="$fillAttr"$strokeAttr$filterAttr />"""
            ShapeKind.ROUNDED_RECT -> {
                val r = layer.shapeCornerRadius * refScale
                """<rect x="${fmt(left)}" y="${fmt(top)}" width="${fmt(w)}" height="${fmt(h)}" rx="${fmt(r)}" ry="${fmt(r)}" fill="$fillAttr"$strokeAttr$filterAttr />"""
            }
            ShapeKind.CIRCLE -> """<circle cx="0" cy="0" r="${fmt(min(w, h) / 2f)}" fill="$fillAttr"$strokeAttr$filterAttr />"""
            ShapeKind.OVAL -> """<ellipse cx="0" cy="0" rx="${fmt(w / 2f)}" ry="${fmt(h / 2f)}" fill="$fillAttr"$strokeAttr$filterAttr />"""
            ShapeKind.TRIANGLE -> """<polygon points="0,${fmt(top)} ${fmt(w / 2f)},${fmt(h / 2f)} ${fmt(left)},${fmt(h / 2f)}" fill="$fillAttr"$strokeAttr$filterAttr />"""
            ShapeKind.DIAMOND -> """<polygon points="0,${fmt(top)} ${fmt(w / 2f)},0 0,${fmt(h / 2f)} ${fmt(left)},0" fill="$fillAttr"$strokeAttr$filterAttr />"""
            ShapeKind.HEXAGON -> {
                val pts = (0 until 6).joinToString(" ") { i ->
                    val a = Math.toRadians((60 * i - 30).toDouble())
                    "${fmt((w / 2f * cos(a)).toFloat())},${fmt((h / 2f * sin(a)).toFloat())}"
                }
                """<polygon points="$pts" fill="$fillAttr"$strokeAttr$filterAttr />"""
            }
            ShapeKind.STAR -> {
                val outerR = min(w, h) / 2f
                val innerR = outerR * 0.45f
                val pts = (0 until 10).joinToString(" ") { i ->
                    val r = if (i % 2 == 0) outerR else innerR
                    val a = Math.toRadians((36 * i - 90).toDouble())
                    "${fmt((r * cos(a)).toFloat())},${fmt((r * sin(a)).toFloat())}"
                }
                """<polygon points="$pts" fill="$fillAttr"$strokeAttr$filterAttr />"""
            }
            ShapeKind.HEART -> {
                val d = "M 0,${fmt(h / 2f - h * 0.08f)} " +
                    "C ${fmt(left - w * 0.05f)},${fmt(h * 0.1f)} ${fmt(left + w * 0.02f)},${fmt(top + h * 0.02f)} 0,${fmt(top + h * 0.30f)} " +
                    "C ${fmt(w / 2f - w * 0.02f)},${fmt(top + h * 0.02f)} ${fmt(w / 2f + w * 0.05f)},${fmt(h * 0.1f)} 0,${fmt(h / 2f - h * 0.08f)} Z"
                """<path d="$d" fill="$fillAttr"$strokeAttr$filterAttr />"""
            }
            ShapeKind.ARROW -> {
                val sh = h * 0.38f / 2f
                val headX = left + w * 0.56f
                val pts = "${fmt(left)},${fmt(-sh)} ${fmt(headX)},${fmt(-sh)} ${fmt(headX)},${fmt(top)} " +
                    "${fmt(w / 2f)},0 ${fmt(headX)},${fmt(h / 2f)} ${fmt(headX)},${fmt(sh)} ${fmt(left)},${fmt(sh)}"
                """<polygon points="$pts" fill="$fillAttr"$strokeAttr$filterAttr />"""
            }
            ShapeKind.SPEECH_BUBBLE -> {
                val bodyH = h * 0.78f
                val bodyBottom = top + bodyH
                val rr = min(w, bodyH) * 0.22f
                val d = "M ${fmt(left + rr)},${fmt(top)} H ${fmt(w / 2f - rr)} " +
                    "Q ${fmt(w / 2f)},${fmt(top)} ${fmt(w / 2f)},${fmt(top + rr)} V ${fmt(bodyBottom - rr)} " +
                    "Q ${fmt(w / 2f)},${fmt(bodyBottom)} ${fmt(w / 2f - rr)},${fmt(bodyBottom)} " +
                    "H ${fmt(w * 0.04f)} L ${fmt(-w * 0.22f)},${fmt(h / 2f)} L ${fmt(-w * 0.14f)},${fmt(bodyBottom)} " +
                    "H ${fmt(left + rr)} Q ${fmt(left)},${fmt(bodyBottom)} ${fmt(left)},${fmt(bodyBottom - rr)} " +
                    "V ${fmt(top + rr)} Q ${fmt(left)},${fmt(top)} ${fmt(left + rr)},${fmt(top)} Z"
                """<path d="$d" fill="$fillAttr"$strokeAttr$filterAttr />"""
            }
        }
        body.append("    ").append(elem).append('\n')
    }

    private fun appendImageLayerSvg(
        layer: CanvasLayer,
        refScale: Float,
        assets: AssetRepository,
        defs: StringBuilder,
        body: StringBuilder,
        nextId: (String) -> String
    ) {
        val rawBmp = when {
            layer.assetPath != null -> assets.loadBitmapFromAsset(layer.assetPath, 1024)
            layer.filePath != null -> assets.loadBitmapFromFile(layer.filePath, 1024)
            else -> null
        } ?: return

        val processed = if (layer.tintEnabled) {
            val copy = Bitmap.createBitmap(rawBmp.width, rawBmp.height, Bitmap.Config.ARGB_8888)
            val c = Canvas(copy)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = PorterDuffColorFilter(layer.tintColor.toInt(), PorterDuff.Mode.SRC_ATOP)
            }
            c.drawBitmap(rawBmp, 0f, 0f, p)
            copy
        } else rawBmp

        val w = layer.imageWidth * refScale
        val h = layer.imageHeight * refScale
        val dataUri = bitmapToDataUri(processed)

        val clipAttr = if (layer.cropCircle) {
            val cid = nextId("img_clip")
            defs.append("""    <clipPath id="$cid"><ellipse cx="0" cy="0" rx="${fmt(w / 2f)}" ry="${fmt(h / 2f)}" /></clipPath>""").append('\n')
            """ clip-path="url(#$cid)""""
        } else ""

        body.append(
            """    <image x="${fmt(-w / 2f)}" y="${fmt(-h / 2f)}" width="${fmt(w)}" height="${fmt(h)}" preserveAspectRatio="none"$clipAttr href="$dataUri" />"""
        ).append('\n')

        if (layer.stroke.enabled && layer.stroke.width > 0f) {
            val sc = hex(layer.stroke.color)
            val sw = fmt(layer.stroke.width * refScale)
            if (layer.cropCircle) {
                body.append("""    <ellipse cx="0" cy="0" rx="${fmt(w / 2f)}" ry="${fmt(h / 2f)}" fill="none" stroke="$sc" stroke-width="$sw" />""").append('\n')
            } else {
                body.append("""    <rect x="${fmt(-w / 2f)}" y="${fmt(-h / 2f)}" width="${fmt(w)}" height="${fmt(h)}" fill="none" stroke="$sc" stroke-width="$sw" />""").append('\n')
            }
        }
    }

    private fun appendDrawLayerSvg(
        layer: CanvasLayer,
        cw: Float,
        ch: Float,
        refScale: Float,
        body: StringBuilder
    ) {
        for (stroke in layer.strokes) {
            if (stroke.isEraser || stroke.points.size < 2) continue
            val d = buildString {
                val p0 = stroke.points[0]
                append("M ${fmt((p0.x - 0.5f) * cw)} ${fmt((p0.y - 0.5f) * ch)}")
                for (i in 1 until stroke.points.size) {
                    val prev = stroke.points[i - 1]
                    val curr = stroke.points[i]
                    val mx = ((prev.x + curr.x) / 2f - 0.5f) * cw
                    val my = ((prev.y + curr.y) / 2f - 0.5f) * ch
                    append(" Q ${fmt((prev.x - 0.5f) * cw)} ${fmt((prev.y - 0.5f) * ch)} ${fmt(mx)} ${fmt(my)}")
                }
                val last = stroke.points.last()
                append(" L ${fmt((last.x - 0.5f) * cw)} ${fmt((last.y - 0.5f) * ch)}")
                if (stroke.fillInside) append(" Z")
            }
            val fill = if (stroke.fillInside) hex(stroke.color) else "none"
            val dash = if (stroke.dashed) """ stroke-dasharray="${fmt(22f * refScale)} ${fmt(16f * refScale)}"""" else ""
            body.append(
                """    <path d="$d" fill="$fill" stroke="${hex(stroke.color)}" stroke-width="${fmt(stroke.strokeWidth * refScale)}" stroke-linecap="round" stroke-linejoin="round"$dash />"""
            ).append('\n')
        }
    }

    private fun buildGradientDef(id: String, spec: GradientSpec): String {
        val c1 = hex(spec.startColor)
        val c2 = hex(spec.endColor)
        val a1 = fmt(alpha(spec.startColor))
        val a2 = fmt(alpha(spec.endColor))
        return when (spec.type) {
            GradientType.LINEAR_HORIZONTAL -> """    <linearGradient id="$id" x1="0%" y1="50%" x2="100%" y2="50%">
      <stop offset="0%" stop-color="$c1" stop-opacity="$a1" />
      <stop offset="100%" stop-color="$c2" stop-opacity="$a2" />
    </linearGradient>"""
            GradientType.LINEAR_VERTICAL -> """    <linearGradient id="$id" x1="50%" y1="0%" x2="50%" y2="100%">
      <stop offset="0%" stop-color="$c1" stop-opacity="$a1" />
      <stop offset="100%" stop-color="$c2" stop-opacity="$a2" />
    </linearGradient>"""
            GradientType.DIAGONAL -> """    <linearGradient id="$id" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="$c1" stop-opacity="$a1" />
      <stop offset="100%" stop-color="$c2" stop-opacity="$a2" />
    </linearGradient>"""
            GradientType.RADIAL -> """    <radialGradient id="$id" cx="50%" cy="50%" r="65%">
      <stop offset="0%" stop-color="$c1" stop-opacity="$a1" />
      <stop offset="100%" stop-color="$c2" stop-opacity="$a2" />
    </radialGradient>"""
        }
    }

    private fun bitmapToDataUri(bmp: Bitmap): String {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return "data:image/png;base64,$b64"
    }

    private fun hex(color: Long): String = String.format(Locale.US, "#%06X", (color and 0xFFFFFFL).toInt())

    private fun alpha(color: Long): Float = ((color ushr 24) and 0xFFL).toFloat() / 255f

    private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
