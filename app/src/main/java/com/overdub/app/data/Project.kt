package com.overdub.app.data

import com.overdub.app.audio.PcmData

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
    val solo: Boolean = false,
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
        synchronized(this) {
            tmp.writeText(json.encodeToString(tracks))
            if (!tmp.renameTo(file)) throw java.io.IOException("couldn't write project.json")
        }
    }

    fun trackFile(t: Track): File = File(File(dir, "tracks"), t.fileName)
}

class LoadResult(val tracks: List<Track>, val pcm: Map<String, PcmData>, val failed: List<String>)

/**
 * Loads audio for each track. [read] returns null when the file is gone: that track is dropped.
 * Any other failure (OOM, corrupt file, IO) keeps the track in the project, without audio,
 * and reports its name, so a transient error never deletes a take.
 */
fun loadTracks(tracks: List<Track>, read: (Track) -> PcmData?): LoadResult {
    val kept = ArrayList<Track>()
    val pcm = HashMap<String, PcmData>()
    val failed = ArrayList<String>()
    for (t in tracks) {
        try {
            val p = read(t) ?: continue
            pcm[t.id] = p
        } catch (e: Throwable) {
            failed += t.name
        }
        kept += t
    }
    return LoadResult(kept, pcm, failed)
}

/** Ids that must not be heard: muted tracks, plus every non-solo track while any track is soloed (as in Logic). */
fun silencedIds(tracks: List<Track>): Set<String> {
    val anySolo = tracks.any { it.solo }
    return tracks.filter { it.muted || (anySolo && !it.solo) }.map { it.id }.toSet()
}
