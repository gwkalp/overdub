package com.overdub.app

import com.overdub.app.data.Track
import com.overdub.app.data.silencedIds
import org.junit.Assert.assertEquals
import org.junit.Test

class SoloTest {
    private fun t(id: String, muted: Boolean = false, solo: Boolean = false) = Track(id, id, "$id.wav", muted = muted, solo = solo)

    @Test fun noSolo_onlyMutedSilenced() =
        assertEquals(setOf("b"), silencedIds(listOf(t("a"), t("b", muted = true), t("c"))))

    @Test fun solo_silencesOthers() =
        assertEquals(setOf("a", "c"), silencedIds(listOf(t("a"), t("b", solo = true), t("c"))))

    @Test fun muteBeatsSolo() =
        assertEquals(setOf("a", "b"), silencedIds(listOf(t("a"), t("b", muted = true, solo = true))))

    @Test fun twoSolos_bothHeard() =
        assertEquals(setOf("c"), silencedIds(listOf(t("a", solo = true), t("b", solo = true), t("c"))))
}
