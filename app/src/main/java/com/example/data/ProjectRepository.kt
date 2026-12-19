package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.model.CanvasDocument
import com.example.model.SavedProjectMeta
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

class ProjectRepository(context: Context) {

    private val projectsDir = File(context.filesDir, "projects").apply { mkdirs() }
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        encodeDefaults = true
    }

    fun saveProject(doc: CanvasDocument, thumbnail: Bitmap?): SavedProjectMeta {
        val updated = doc.copy(updatedAt = System.currentTimeMillis())
        val docFile = File(projectsDir, "${updated.id}.json")
        docFile.writeText(json.encodeToString(updated))

        var thumbPath: String? = null
        if (thumbnail != null) {
            val thumbFile = File(projectsDir, "${updated.id}_thumb.png")
            FileOutputStream(thumbFile).use { out ->
                thumbnail.compress(Bitmap.CompressFormat.PNG, 85, out)
            }
            thumbPath = thumbFile.absolutePath
        }
        return SavedProjectMeta(
            id = updated.id,
            name = updated.name,
            width = updated.width,
            height = updated.height,
            updatedAt = updated.updatedAt,
            thumbnailPath = thumbPath
        )
    }

    fun saveAutosave(doc: CanvasDocument) {
        runCatching {
            val file = File(projectsDir, "_autosave.json")
            file.writeText(json.encodeToString(doc.copy(updatedAt = System.currentTimeMillis())))
        }
    }

    fun loadAutosave(): CanvasDocument? {
        return runCatching {
            val file = File(projectsDir, "_autosave.json")
            if (!file.exists()) return null
            json.decodeFromString<CanvasDocument>(file.readText())
        }.getOrNull()
    }

    fun listProjects(): List<SavedProjectMeta> {
        return projectsDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json") && !it.name.startsWith("_") }
            ?.mapNotNull { file ->
                runCatching {
                    val doc = json.decodeFromString<CanvasDocument>(file.readText())
                    val thumbFile = File(projectsDir, "${doc.id}_thumb.png")
                    SavedProjectMeta(
                        id = doc.id,
                        name = doc.name,
                        width = doc.width,
                        height = doc.height,
                        updatedAt = doc.updatedAt,
                        thumbnailPath = thumbFile.takeIf { it.exists() }?.absolutePath
                    )
                }.getOrNull()
            }
            ?.sortedByDescending { it.updatedAt }
            .orEmpty()
    }

    fun loadProject(id: String): CanvasDocument? {
        return runCatching {
            val file = File(projectsDir, "$id.json")
            if (!file.exists()) return null
            json.decodeFromString<CanvasDocument>(file.readText())
        }.getOrNull()
    }

    fun deleteProject(id: String) {
        File(projectsDir, "$id.json").delete()
        File(projectsDir, "${id}_thumb.png").delete()
    }

    fun renameProject(id: String, newName: String): SavedProjectMeta? {
        val doc = loadProject(id) ?: return null
        return saveProject(doc.copy(name = newName), null)
    }
}
