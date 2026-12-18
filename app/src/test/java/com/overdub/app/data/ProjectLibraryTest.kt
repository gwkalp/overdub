package com.overdub.app.data

import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class ProjectLibraryTest {
    private fun root() = Files.createTempDirectory("libtest").toFile()

    @Test fun emptyRoot_createsProject1() {
        val lib = ProjectLibrary(root())
        val all = lib.ensureOne()
        assertEquals(listOf("Project 1"), all.map { it.name })
    }

    @Test fun legacyProject_migratedAsProject1_withTracks() {
        val r = root()
        ProjectStore(r).save(listOf(Track("a", "Kanal 1", "a.wav")))
        r.resolve("tracks").mkdirs(); r.resolve("tracks/a.wav").writeText("pcm")
        val lib = ProjectLibrary(r)
        val p = lib.ensureOne().single()
        assertEquals("Project 1", p.name)
        val store = lib.store(p.id)
        assertEquals("Kanal 1", store.load().single().name)
        assertEquals("pcm", store.trackFile(Track("a", "Kanal 1", "a.wav")).readText())
        assertFalse(r.resolve("project.json").exists())
        assertFalse(r.resolve("tracks").exists())
    }

    @Test fun create_namesNextFreeNumber() {
        val lib = ProjectLibrary(root())
        lib.ensureOne()
        val p2 = lib.create()
        assertEquals("Project 2", p2.name)
        lib.delete(lib.list().first { it.name == "Project 1" }.id)
        assertEquals("Project 1", lib.create().name)
        assertEquals(listOf("Project 2", "Project 1"), lib.list().map { it.name })
    }

    @Test fun rename_persists() {
        val r = root()
        val p = ProjectLibrary(r).ensureOne().single()
        ProjectLibrary(r).rename(p.id, "Demo")
        assertEquals("Demo", ProjectLibrary(r).list().single().name)
    }

    @Test fun delete_removesFolder() {
        val r = root()
        val lib = ProjectLibrary(r)
        val p = lib.ensureOne().single()
        lib.store(p.id).save(listOf(Track("a", "x", "a.wav")))
        lib.delete(p.id)
        assertTrue(lib.list().isEmpty())
        assertFalse(r.resolve("projects/${p.id}").exists())
    }

    @Test fun corruptIndex_rebuiltFromFolders() {
        val r = root()
        val lib = ProjectLibrary(r)
        val p = lib.ensureOne().single()
        r.resolve("projects.json").writeText("{bad")
        assertEquals(listOf(p.id), ProjectLibrary(r).list().map { it.id })
    }
}
