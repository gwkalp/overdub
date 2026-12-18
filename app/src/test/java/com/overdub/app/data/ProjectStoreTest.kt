package com.overdub.app.data

import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class ProjectStoreTest {
    private fun dir() = Files.createTempDirectory("projtest").toFile()

    @Test fun save_thenLoad_roundTrips() {
        val d = dir()
        val tracks = listOf(Track("a", "Kanal 1", "a.wav", 0.8f, -0.5f, true), Track("b", "beat.mp3", "b.wav"))
        ProjectStore(d).save(tracks)
        assertEquals(tracks, ProjectStore(d).load())
    }

    @Test fun load_missingFile_empty() {
        assertTrue(ProjectStore(dir()).load().isEmpty())
    }

    @Test fun load_corruptJson_empty() {
        val d = dir()
        d.resolve("project.json").writeText("{not json")
        assertTrue(ProjectStore(d).load().isEmpty())
    }

    @Test fun trackFile_inTracksDir() {
        val d = dir()
        assertEquals(d.resolve("tracks/x.wav"), ProjectStore(d).trackFile(Track("x", "n", "x.wav")))
    }
}
