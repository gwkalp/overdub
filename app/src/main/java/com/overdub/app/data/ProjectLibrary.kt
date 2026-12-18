package com.overdub.app.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class ProjectInfo(val id: String, val name: String, val created: Long = 0)

/**
 * Projects live in root/projects/<id>/ (project.json + tracks/ + meta.json).
 * Each folder describes itself, so there is no index file to get out of step or corrupt.
 */
class ProjectLibrary(private val root: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val dir get() = File(root, "projects")
    private fun meta(id: String) = File(File(dir, id), "meta.json")

    fun list(): List<ProjectInfo> =
        (dir.listFiles { f -> f.isDirectory } ?: emptyArray()).mapNotNull { f ->
            runCatching { json.decodeFromString<ProjectInfo>(meta(f.name).readText()) }.getOrNull()
                ?.copy(id = f.name)
                ?: ProjectInfo(f.name, f.name, f.lastModified())
        }.sortedWith(compareBy({ it.created }, { it.id }))

    fun store(id: String) = ProjectStore(File(dir, id))

    /** Moves a pre-projects install into "Project 1"; creates "Project 1" when there is nothing. */
    fun ensureOne(): List<ProjectInfo> {
        val legacy = File(root, "project.json")
        if (legacy.exists()) {
            val p = create()
            val d = File(dir, p.id)
            legacy.renameTo(File(d, "project.json"))
            File(root, "tracks").takeIf { it.exists() }?.renameTo(File(d, "tracks"))
        }
        if (list().isEmpty()) create()
        return list()
    }

    fun create(): ProjectInfo {
        val all = list()
        val used = all.map { it.name }.toSet()
        val name = generateSequence(1) { it + 1 }.map { "Project $it" }.first { it !in used }
        val created = maxOf(System.currentTimeMillis(), (all.maxOfOrNull { it.created } ?: 0) + 1)
        val p = ProjectInfo(UUID.randomUUID().toString(), name, created)
        File(dir, p.id).mkdirs()
        writeMeta(p)
        return p
    }

    fun rename(id: String, name: String) {
        val p = list().firstOrNull { it.id == id } ?: return
        writeMeta(p.copy(name = name))
    }

    fun delete(id: String) { File(dir, id).deleteRecursively() }

    private fun writeMeta(p: ProjectInfo) {
        val tmp = File(File(dir, p.id), "meta.json.tmp")
        tmp.writeText(json.encodeToString(p))
        if (!tmp.renameTo(meta(p.id))) throw java.io.IOException("couldn't write meta.json")
    }
}
