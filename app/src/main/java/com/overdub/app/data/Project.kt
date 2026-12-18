package com.overdub.app.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class Track(
    val id: String,
    val name: String,
    val fileName: String,
    val volume: Float = 1f,
    val pan: Float = 0f,
    val muted: Boolean = false,
    val eqLow: Float = 0f,
    val eqMid: Float = 0f,
    val eqHigh: Float = 0f,
    val reverb: Float = 0f,
)

class ProjectStore(private val dir: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val file get() = File(dir, "project.json")

    fun load(): List<Track> = try {
        if (file.exists()) json.decodeFromString<List<Track>>(file.readText()) else emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    fun save(tracks: List<Track>) {
        dir.mkdirs()
        val tmp = File(dir, "project.json.tmp")
        tmp.writeText(json.encodeToString(tracks))
        tmp.renameTo(file)
    }

    fun trackFile(t: Track): File = File(File(dir, "tracks"), t.fileName)
}
