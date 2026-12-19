package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.BackgroundMode
import com.example.model.CanvasBackground
import com.example.model.FontItem
import com.example.model.GradientSpec
import com.example.model.GradientType
import com.example.model.PresetTemplate
import com.example.model.QuoteItem
import com.example.model.ShadowSpec
import com.example.model.StickerItem
import com.example.model.StrokeSpec
import com.example.model.TextStylePreset
import com.example.model.ThreeDSpec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class AssetRepository(private val context: Context) {

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()
    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()
    private val customFontsDir = File(context.filesDir, "fonts").apply { mkdirs() }

    private val json = Json { ignoreUnknownKeys = true }

    fun loadFonts(): List<FontItem> {
        val list = mutableListOf<FontItem>()
        // Bundled UI/Display fonts
        list.add(FontItem("system:space_grotesk", "Space Grotesk", "Default"))
        list.add(FontItem("system:plus_jakarta", "Plus Jakarta", "Default"))
        list.add(FontItem("system:jetbrains_mono", "JetBrains Mono", "Default"))
        list.add(FontItem("system:sans_bold", "Roboto Bold", "Default"))
        list.add(FontItem("system:serif", "Classic Serif", "Default"))
        list.add(FontItem("system:monospace", "Monospace", "Default"))

        // Extracted PixelLab fonts from assets/fonts/
        val assetManager = context.assets
        val topEntries = runCatching { assetManager.list("fonts") ?: emptyArray() }.getOrDefault(emptyArray())
        for (cat in topEntries.sorted()) {
            if (cat == "list") continue
            val files = runCatching { assetManager.list("fonts/$cat") ?: emptyArray() }.getOrDefault(emptyArray())
            for (file in files.sorted()) {
                if (file.endsWith(".ttf", true) || file.endsWith(".otf", true)) {
                    val cleanName = file.substringBeforeLast('.')
                        .replace(".[fontvir.us]", "")
                        .replace("PERSONAL USE", "")
                        .trim()
                        .ifEmpty { file }
                    val path = "fonts/$cat/$file"
                    list.add(
                        FontItem(
                            id = "asset:$path",
                            displayName = cleanName,
                            category = cat.replace(" Font", ""),
                            assetPath = path
                        )
                    )
                }
            }
        }

        // User-imported custom fonts
        val customFiles = customFontsDir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".ttf", true) || it.name.endsWith(".otf", true)) }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
        for (f in customFiles) {
            list.add(
                FontItem(
                    id = "file:${f.absolutePath}",
                    displayName = f.nameWithoutExtension,
                    category = "My Fonts",
                    filePath = f.absolutePath
                )
            )
        }
        return list
    }

    fun importFont(uri: Uri, displayName: String?): FontItem? {
        return runCatching {
            val safeBase = (displayName ?: "custom_font_${System.currentTimeMillis()}")
                .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
            val finalName = if (safeBase.endsWith(".ttf", true) || safeBase.endsWith(".otf", true)) {
                safeBase
            } else {
                "$safeBase.ttf"
            }
            val dest = File(customFontsDir, finalName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            } ?: return null
            // Validate typeface loads
            val tf = Typeface.createFromFile(dest)
            typefaceCache["file:${dest.absolutePath}"] = tf
            FontItem(
                id = "file:${dest.absolutePath}",
                displayName = dest.nameWithoutExtension,
                category = "My Fonts",
                filePath = dest.absolutePath
            )
        }.getOrNull()
    }

    fun getTypeface(fontId: String): Typeface {
        typefaceCache[fontId]?.let { return it }
        val tf = runCatching {
            when {
                fontId == "system:space_grotesk" -> ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
                fontId == "system:plus_jakarta" -> ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
                fontId == "system:jetbrains_mono" -> ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
                fontId == "system:sans_bold" -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                fontId == "system:serif" -> Typeface.SERIF
                fontId == "system:monospace" -> Typeface.MONOSPACE
                fontId.startsWith("asset:") -> Typeface.createFromAsset(context.assets, fontId.removePrefix("asset:"))
                fontId.startsWith("file:") -> Typeface.createFromFile(File(fontId.removePrefix("file:")))
                else -> ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
            }
        }.getOrDefault(Typeface.DEFAULT_BOLD)
        typefaceCache[fontId] = tf
        return tf
    }

    fun loadBitmapFromAsset(assetPath: String, maxDim: Int = 1024): Bitmap? {
        val cacheKey = "asset:$assetPath:$maxDim"
        bitmapCache[cacheKey]?.takeIf { !it.isRecycled }?.let { return it }
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val sample = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim, maxDim)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            if (bmp != null) bitmapCache[cacheKey] = bmp
            bmp
        }.getOrNull()
    }

    fun loadBitmapFromFile(filePath: String, maxDim: Int = 1440): Bitmap? {
        val cacheKey = "file:$filePath:$maxDim"
        bitmapCache[cacheKey]?.takeIf { !it.isRecycled }?.let { return it }
        return runCatching {
            val file = File(filePath)
            if (!file.exists()) return null
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, boundsOpts)
            val sample = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim, maxDim)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeFile(filePath, decodeOpts)
            if (bmp != null) bitmapCache[cacheKey] = bmp
            bmp
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun loadPresets(): List<PresetTemplate> {
        val results = mutableListOf<PresetTemplate>()
        val presetDirs = runCatching { context.assets.list("presets") ?: emptyArray() }
            .getOrDefault(emptyArray())
            .sortedBy { it.substringBefore('.').toIntOrNull() ?: 999 }

        val friendlyNames = mapOf(
            "1.default" to "Default",
            "2.a4" to "Minimal",
            "3.a4 landscape" to "Silver Mist",
            "4.a3" to "Sunset Glow",
            "5.Instagram" to "Midnight",
            "6.yttms" to "Berry Velvet",
            "7.ytcb" to "Deep Ocean",
            "8.fbcps" to "Emerald",
            "88.fbgps" to "Royal Indigo",
            "9.love" to "Crimson Love",
            "99.twitter" to "Azure Studio"
        )

        for (dir in presetDirs) {
            val dataPath = "presets/$dir/data.plab"
            val thumbPath = "presets/$dir/thumb"
            val firstLine = runCatching {
                context.assets.open(dataPath).bufferedReader().use { it.readLine() }
            }.getOrNull() ?: continue

            val obj = runCatching { json.parseToJsonElement(firstLine).jsonObject }.getOrNull()
            val gradRaw = obj?.get("bgGradientV2")?.jsonPrimitive?.content
            val bgColorInt = obj?.get("bgColor")?.jsonPrimitive?.content?.toLongOrNull()
            val bg = parsePlabGradient(gradRaw)
                ?: CanvasBackground(BackgroundMode.SOLID, solidColor = bgColorInt?.let { it and 0xFFFFFFFFL } ?: 0xFF152036)

            val rawW = obj?.get("bgActualWidth")?.jsonPrimitive?.content?.toIntOrNull() ?: 1080
            val rawH = obj?.get("bgActualHeight")?.jsonPrimitive?.content?.toIntOrNull() ?: 1080
            // Normalize huge preset dimensions (like 9000x5064) into crisp practical working canvas sizes
            val maxEdge = 1600f
            val scale = if (maxOf(rawW, rawH) > maxEdge) maxEdge / maxOf(rawW, rawH) else 1f
            val w = (rawW * scale).toInt().coerceIn(400, 1920)
            val h = (rawH * scale).toInt().coerceIn(400, 1920)

            val displayName = friendlyNames[dir] ?: dir.substringAfter('.').replaceFirstChar { it.uppercase() }
            results.add(
                PresetTemplate(
                    id = dir,
                    name = displayName,
                    thumbAssetPath = thumbPath,
                    width = w,
                    height = h,
                    background = bg,
                    sampleText = if (dir.contains("love", true)) "Love" else "New Text",
                    textColor = 0xFFFFFFFF,
                    is3D = dir == "1.default" || dir == "9.love" || dir == "99.twitter"
                )
            )
        }
        return results
    }

    private fun parsePlabGradient(raw: String?): CanvasBackground? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val parts = raw.split(";")
            if (parts.size < 4) return null
            val typeCode = parts[1].toIntOrNull() ?: 3
            val colorTokens = parts[3].split("/")
            val c1 = colorTokens.getOrNull(0)?.toLongOrNull()?.let { it and 0xFFFFFFFFL } ?: 0xFF041E42
            val c2 = colorTokens.getOrNull(1)?.toLongOrNull()?.let { it and 0xFFFFFFFFL } ?: 0xFF000C1F
            val gType = when (typeCode) {
                4 -> GradientType.RADIAL
                else -> GradientType.DIAGONAL
            }
            CanvasBackground(
                mode = BackgroundMode.GRADIENT,
                gradient = GradientSpec(type = gType, startColor = c1, endColor = c2)
            )
        }.getOrNull()
    }

    fun loadStickers(): List<StickerItem> {
        val items = mutableListOf<StickerItem>()
        val groups = listOf(
            "emojis" to "Emojis",
            "stickers" to "Stickers",
            "pro_stickers" to "Badges"
        )
        for ((root, category) in groups) {
            val subdirs = runCatching { context.assets.list(root) ?: emptyArray() }.getOrDefault(emptyArray()).sorted()
            for (sub in subdirs) {
                val files = runCatching { context.assets.list("$root/$sub") ?: emptyArray() }.getOrDefault(emptyArray()).sorted()
                for (f in files) {
                    if (f.endsWith(".png", true) || f.endsWith(".jpg", true)) {
                        val path = "$root/$sub/$f"
                        items.add(
                            StickerItem(
                                id = path,
                                name = f.substringBeforeLast('.').replace('-', ' ').replace('_', ' ')
                                    .replaceFirstChar { it.uppercase() },
                                category = category,
                                assetPath = path
                            )
                        )
                    }
                }
            }
        }
        return items
    }

    fun loadBackgroundAssets(): List<String> {
        val paths = mutableListOf<String>()
        val subdirs = runCatching { context.assets.list("bg") ?: emptyArray() }.getOrDefault(emptyArray()).sorted()
        for (sub in subdirs) {
            val files = runCatching { context.assets.list("bg/$sub") ?: emptyArray() }.getOrDefault(emptyArray()).sorted()
            for (f in files) {
                paths.add("bg/$sub/$f")
            }
        }
        return paths
    }

    fun loadQuotes(): List<QuoteItem> {
        val quotes = mutableListOf<QuoteItem>()
        val langs = runCatching { context.assets.list("quotes") ?: emptyArray() }.getOrDefault(emptyArray()).sorted()
        for (lang in langs) {
            val langLabel = when (lang) {
                "en" -> "English"
                else -> lang
            }
            val files = runCatching { context.assets.list("quotes/$lang") ?: emptyArray() }.getOrDefault(emptyArray()).sorted()
            for (file in files) {
                val category = file.substringAfter('.').ifEmpty { file }
                val raw = runCatching {
                    context.assets.open("quotes/$lang/$file").bufferedReader(Charsets.UTF_8).use { it.readText() }
                }.getOrNull() ?: continue
                runCatching {
                    val arr = json.parseToJsonElement(raw).jsonObject["quotes"]?.jsonArray ?: return@runCatching
                    for (el in arr) {
                        val txt = el.jsonPrimitive.content.trim()
                        if (txt.isNotEmpty()) {
                            quotes.add(QuoteItem(txt, category, langLabel))
                        }
                    }
                }
            }
        }
        return quotes
    }

    fun loadTextStylePresets(): List<TextStylePreset> {
        return listOf(
            TextStylePreset(
                id = "gold_3d",
                name = "Gold 3D",
                color = 0xFFFFD54F,
                useGradient = true,
                gradient = GradientSpec(GradientType.LINEAR_VERTICAL, 0xFFFFF176, 0xFFFF8F00),
                stroke = StrokeSpec(true, 0xFF3E2723, 5f),
                shadow = ShadowSpec(true, 0xCC000000, 18f, 0f, 10f),
                threeD = ThreeDSpec(true, 16, 0xFF6D4C00, 0.35f, 0.65f),
                emboss = true
            ),
            TextStylePreset(
                id = "neon_cyan",
                name = "Neon Blue",
                color = 0xFF40C4FF,
                stroke = StrokeSpec(true, 0xFF0091EA, 3f),
                shadow = ShadowSpec(true, 0xFF00B0FF, 32f, 0f, 0f, outerGlow = true),
                fontId = "system:space_grotesk"
            ),
            TextStylePreset(
                id = "retro_pop",
                name = "Retro Pop",
                color = 0xFFFFEB3B,
                stroke = StrokeSpec(true, 0xFF1A1A2E, 8f),
                threeD = ThreeDSpec(true, 18, 0xFFE91E63, 0.55f, 0.55f),
                shadow = ShadowSpec(true, 0xAA000000, 10f, 6f, 8f)
            ),
            TextStylePreset(
                id = "clean_badge",
                name = "Studio Pill",
                color = 0xFFFFFFFF,
                bgEnabled = true,
                bgColor = 0xFF007DE3,
                shadow = ShadowSpec(true, 0x99000000, 14f, 0f, 6f)
            ),
            TextStylePreset(
                id = "mirror_white",
                name = "Reflection",
                color = 0xFFFFFFFF,
                useGradient = true,
                gradient = GradientSpec(GradientType.LINEAR_VERTICAL, 0xFFFFFFFF, 0xFFB3E5FC),
                shadow = ShadowSpec(true, 0x99000000, 16f, 0f, 6f),
                reflection = true
            ),
            TextStylePreset(
                id = "crimson_fire",
                name = "Fire Grad",
                color = 0xFFFF5252,
                useGradient = true,
                gradient = GradientSpec(GradientType.LINEAR_VERTICAL, 0xFFFFEB3B, 0xFFD50000),
                stroke = StrokeSpec(true, 0xFF210505, 6f),
                shadow = ShadowSpec(true, 0xCCFF1744, 20f, 0f, 6f),
                threeD = ThreeDSpec(true, 12, 0xFF560000, 0.25f, 0.7f)
            ),
            TextStylePreset(
                id = "classic_dark",
                name = "Minimal",
                color = 0xFF111827,
                bgEnabled = true,
                bgColor = 0xFFF8FAFC,
                fontId = "system:serif"
            ),
            TextStylePreset(
                id = "emerald_3d",
                name = "Emerald",
                color = 0xFF69F0AE,
                useGradient = true,
                gradient = GradientSpec(GradientType.LINEAR_VERTICAL, 0xFFB9F6CA, 0xFF00C853),
                stroke = StrokeSpec(true, 0xFF00331A, 5f),
                threeD = ThreeDSpec(true, 14, 0xFF004D40, 0.4f, 0.6f),
                shadow = ShadowSpec(true, 0xAA000000, 14f, 4f, 8f)
            )
        )
    }

    fun copyUriToInternalStorage(uri: Uri, prefix: String = "img"): String? {
        return runCatching {
            val dir = File(context.filesDir, "imports").apply { mkdirs() }
            val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            } ?: return null
            dest.absolutePath
        }.getOrNull()
    }
}
