package com.example

import com.example.data.local.AppLanguage
import com.example.data.remote.KaizenReview
import com.example.ui.model.StudioText
import com.example.ui.util.ReviewImageHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KaizenCreditsUnitTest {

    @Test
    fun `review button shows prompt when no contributors yet`() {
        val en = StudioText(AppLanguage.ENGLISH)
        val hi = StudioText(AppLanguage.HINDI)

        assertEquals("App Reviews • Write First Review", en.kaizenCreditsButtonLabel(emptyList(), 0))
        assertEquals("ऐप रिव्यू • पहला रिव्यू लिखें", hi.kaizenCreditsButtonLabel(emptyList(), 0))
    }

    @Test
    fun `review button embeds contributor names dynamically`() {
        val en = StudioText(AppLanguage.ENGLISH)
        val single = en.kaizenCreditsButtonLabel(listOf("  Rahul  "), shippedCount = 0)
        assertEquals("App Reviews • By Rahul", single)

        val multiple = en.kaizenCreditsButtonLabel(
            listOf("Rahul", "Aman", "Rahul", "Priya", "Neha"),
            shippedCount = 2
        )
        assertEquals("Review Updates (2) • Rahul, Aman +2", multiple)
    }

    @Test
    fun `review pillar labels cover all supported categories`() {
        val hi = StudioText(AppLanguage.HINDI)
        assertEquals("UI / UX", hi.kaizenPillarLabelFor("ui_ux"))
        assertTrue(hi.kaizenPillarLabelFor("upload_speed").isNotBlank())
        assertTrue(hi.kaizenPillarLabelFor("thumbnails_seo").isNotBlank())
        assertTrue(hi.kaizenPillarLabelFor("scheduling").isNotBlank())
        assertEquals("AI Coach", hi.kaizenPillarLabelFor("ai_coach"))
    }

    @Test
    fun `review image scaling keeps aspect ratio within max bounds`() {
        val (w1, h1) = ReviewImageHelper.scaleDimensionsToMax(2160, 1080, 720)
        assertEquals(720, w1)
        assertEquals(360, h1)

        val (w2, h2) = ReviewImageHelper.scaleDimensionsToMax(400, 600, 720)
        assertEquals(400, w2)
        assertEquals(600, h2)

        assertTrue(ReviewImageHelper.computeInSampleSize(4000, 3000, 720) >= 2)
    }

    @Test
    fun `shareable review text formats reviewer, suggestion and area cleanly`() {
        val en = StudioText(AppLanguage.ENGLISH)
        val review = KaizenReview(
            id = "rev_1",
            reviewerName = "Aman",
            pillar = "ui_ux",
            currentIssue = "Button label was unclear",
            proposedImprovement = "Add image attachment support in reviews",
            expectedBenefit = "Users can report bugs clearly"
        )
        val formatted = ReviewImageHelper.formatShareableReviewText(review, en)
        assertTrue(formatted.contains("By Aman"))
        assertTrue(formatted.contains("UI / UX"))
        assertTrue(formatted.contains("Add image attachment support in reviews"))
        assertTrue(formatted.contains("Button label was unclear"))
        assertTrue(formatted.contains("Users can report bugs clearly"))
    }
}
