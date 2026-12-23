package com.sewagetrace.app

import com.sewagetrace.app.data.EvidenceNote
import com.sewagetrace.app.data.resolveEvidenceNote
import com.sewagetrace.app.model.Evidence
import com.sewagetrace.app.model.EvidenceDim
import org.junit.Assert.assertEquals
import org.junit.Test

/** 回归测试：确保已修复的界面与业务缺陷不会回退 */
class BugFixesTest {

    @Test fun evidenceNote_cloudFreeTextWithZeroResId_doesNotReturnZeroRes() {
        val e = Evidence(
            dim = EvidenceDim.COLOR_TURBIDITY,
            weight = 78,
            noteRes = "Dark turbid effluent with persistent surface foam.",
            noteResId = 0
        )
        assertEquals(
            EvidenceNote.Text("Dark turbid effluent with persistent surface foam."),
            resolveEvidenceNote(e)
        )
    }

    @Test fun evidenceNote_cloudFreeTextWithNullResId_returnsText() {
        val e = Evidence(
            dim = EvidenceDim.FOAM_OIL,
            weight = 65,
            noteRes = "Iridescent oil film near drainage pipe.",
            noteResId = null
        )
        assertEquals(
            EvidenceNote.Text("Iridescent oil film near drainage pipe."),
            resolveEvidenceNote(e)
        )
    }

    @Test fun evidenceNote_onDeviceKey_mapsToStringResource() {
        val e = Evidence(
            dim = EvidenceDim.COLOR_TURBIDITY,
            weight = 70,
            noteRes = "color_dark"
        )
        assertEquals(EvidenceNote.Res(R.string.note_color_dark), resolveEvidenceNote(e))
    }

    @Test fun evidenceNote_demoSceneKey_andSeedSampleKey_mapToStringResources() {
        val sceneEv = Evidence(EvidenceDim.COLOR_TURBIDITY, 85, noteRes = "scene_heavy_note")
        val seedEv = Evidence(EvidenceDim.COLOR_TURBIDITY, 55, sampleKey = "ev_heavy_color")
        assertEquals(EvidenceNote.Res(R.string.scene_heavy_note), resolveEvidenceNote(sceneEv))
        assertEquals(EvidenceNote.Res(R.string.ev_heavy_color), resolveEvidenceNote(seedEv))
    }

    @Test fun evidenceNote_explicitPositiveResId_takesPriority() {
        val e = Evidence(
            dim = EvidenceDim.QUALITY,
            weight = 80,
            noteRes = "quality",
            noteResId = R.string.ev_blurred
        )
        assertEquals(EvidenceNote.Res(R.string.ev_blurred), resolveEvidenceNote(e))
    }
}
