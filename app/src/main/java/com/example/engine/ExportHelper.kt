package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.AssetRepository
import com.example.model.CanvasDocument
import com.example.model.ExportFormat
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ExportHelper {

    fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        format: ExportFormat,
        jpgQuality: Int
    ): Uri? {
        val safeName = sanitizeName(fileName)
        val fullName = "${safeName}_${System.currentTimeMillis()}.${format.extension}"
        val compressFormat = if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val quality = if (format == ExportFormat.PNG) 100 else jpgQuality.coerceIn(10, 100)

        return runCatching {
            val resolver = context.contentResolver
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fullName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PixelLab")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(collection, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(compressFormat, quality, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }.getOrNull()
    }

    fun renderPdfBytes(
        doc: CanvasDocument,
        renderer: CanvasRenderer,
        width: Int,
        height: Int
    ): ByteArray {
        val pageW = width.coerceIn(100, 4096)
        val pageH = height.coerceIn(100, 4096)
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
        val page = pdf.startPage(pageInfo)
        renderer.drawDocument(
            canvas = page.canvas,
            doc = doc,
            destRect = RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()),
            forExport = true,
            showGrid = false,
            selectedLayerId = null
        )
        pdf.finishPage(page)
        val out = ByteArrayOutputStream()
        pdf.writeTo(out)
        pdf.close()
        return out.toByteArray()
    }

    fun saveDocumentFile(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        format: ExportFormat
    ): Uri? {
        val safeName = sanitizeName(fileName)
        val fullName = "${safeName}_${System.currentTimeMillis()}.${format.extension}"

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fullName)
                    put(MediaStore.Downloads.MIME_TYPE, format.mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/PixelLab")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(collection, values) ?: return null
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                    "PixelLab"
                ).apply { mkdirs() }
                val file = File(dir, fullName)
                FileOutputStream(file).use { it.write(bytes) }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }.getOrNull()
    }

    fun saveSvg(
        context: Context,
        doc: CanvasDocument,
        assets: AssetRepository,
        width: Int,
        height: Int
    ): Uri? {
        val svgText = SvgExporter.generateSvg(doc, assets, width, height)
        return saveDocumentFile(
            context = context,
            bytes = svgText.toByteArray(Charsets.UTF_8),
            fileName = doc.name,
            format = ExportFormat.SVG
        )
    }

    fun savePdf(
        context: Context,
        doc: CanvasDocument,
        renderer: CanvasRenderer,
        width: Int,
        height: Int
    ): Uri? {
        val pdfBytes = renderPdfBytes(doc, renderer, width, height)
        return saveDocumentFile(
            context = context,
            bytes = pdfBytes,
            fileName = doc.name,
            format = ExportFormat.PDF
        )
    }

    fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        format: ExportFormat = ExportFormat.PNG,
        jpgQuality: Int = 95
    ): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val file = File(dir, "pixellab_share_${System.currentTimeMillis()}.${format.extension}")
            val compressFormat = if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            FileOutputStream(file).use { out ->
                bitmap.compress(compressFormat, jpgQuality, out)
            }
            shareFile(context, file, format.mimeType, "Share Design")
        }.getOrDefault(false)
    }

    fun shareBytes(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        format: ExportFormat
    ): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val safeName = sanitizeName(fileName)
            val file = File(dir, "${safeName}_${System.currentTimeMillis()}.${format.extension}")
            FileOutputStream(file).use { it.write(bytes) }
            shareFile(context, file, format.mimeType, "Share ${format.extension.uppercase()}")
        }.getOrDefault(false)
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String): Boolean {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
        return true
    }

    private fun sanitizeName(fileName: String): String =
        fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").ifBlank { "pixellab_design" }
}
