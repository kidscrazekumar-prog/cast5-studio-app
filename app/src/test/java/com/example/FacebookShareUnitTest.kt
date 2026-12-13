package com.example

import com.example.data.local.AppLanguage
import com.example.ui.model.StudioText
import com.example.util.FacebookShareHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FacebookShareUnitTest {

    @Test
    fun buildFacebookCaption_addsReelsHashtagForShortsWhenMissing() {
        val caption = FacebookShareHelper.buildFacebookCaption(
            title = "Morning Studio Vlog",
            description = "Quick studio lighting setup",
            tagsCsv = "tech, creator tips, #YouTube",
            isShortOrReel = true
        )
        assertTrue(caption.contains("Morning Studio Vlog"))
        assertTrue(caption.contains("Quick studio lighting setup"))
        assertTrue(caption.contains("#Reels"))
        assertTrue(caption.contains("#tech"))
        assertTrue(caption.contains("#creatortips"))
        assertTrue(caption.contains("#YouTube"))
    }

    @Test
    fun buildFacebookCaption_doesNotDuplicateExistingReelsTag() {
        val caption = FacebookShareHelper.buildFacebookCaption(
            title = "Test Video",
            description = "",
            tagsCsv = "#reels, tutorial",
            isShortOrReel = true
        )
        val reelsMatches = Regex("#reels", RegexOption.IGNORE_CASE).findAll(caption).count()
        assertEquals(1, reelsMatches)
        assertFalse(caption.contains("##"))
    }

    @Test
    fun studioStrings_haveHindiAndEnglishFacebookLabels() {
        val hi = StudioText(AppLanguage.HINDI)
        val en = StudioText(AppLanguage.ENGLISH)
        assertTrue(hi.shareFacebookBtn.contains("Facebook"))
        assertTrue(en.shareFacebookBtn.contains("Facebook"))
        assertTrue(hi.fbReminderScheduledMsg("10:00 AM").contains("10:00 AM"))
        assertTrue(en.fbReminderScheduledMsg("10:00 AM").contains("10:00 AM"))
    }
}
