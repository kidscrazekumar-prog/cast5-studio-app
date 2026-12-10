package com.example

import com.example.data.local.AppLanguage
import com.example.ui.model.StudioText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KaizenCreditsUnitTest {

    @Test
    fun `kaizen button shows prompt when no contributors yet`() {
        val en = StudioText(AppLanguage.ENGLISH)
        val hi = StudioText(AppLanguage.HINDI)

        assertEquals("Kaizen Credits • Add Your Name", en.kaizenCreditsButtonLabel(emptyList(), 0))
        assertEquals("Kaizen सुधार • अपना नाम जोड़ें", hi.kaizenCreditsButtonLabel(emptyList(), 0))
    }

    @Test
    fun `kaizen button embeds contributor names dynamically`() {
        val en = StudioText(AppLanguage.ENGLISH)
        val single = en.kaizenCreditsButtonLabel(listOf("  Rahul  "), shippedCount = 0)
        assertEquals("Kaizen Credits • By Rahul", single)

        val multiple = en.kaizenCreditsButtonLabel(
            listOf("Rahul", "Aman", "Rahul", "Priya", "Neha"),
            shippedCount = 2
        )
        assertEquals("Kaizen Updates (2) • Rahul, Aman +2", multiple)
    }

    @Test
    fun `kaizen pillar labels cover all supported pillars`() {
        val hi = StudioText(AppLanguage.HINDI)
        assertEquals("UI / UX", hi.kaizenPillarLabelFor("ui_ux"))
        assertTrue(hi.kaizenPillarLabelFor("upload_speed").isNotBlank())
        assertTrue(hi.kaizenPillarLabelFor("thumbnails_seo").isNotBlank())
        assertTrue(hi.kaizenPillarLabelFor("scheduling").isNotBlank())
        assertEquals("AI Coach", hi.kaizenPillarLabelFor("ai_coach"))
    }
}
