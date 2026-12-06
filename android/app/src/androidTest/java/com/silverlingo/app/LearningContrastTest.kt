package com.silverlingo.app

import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextStyle
import com.silverlingo.app.ui.theme.Typography
import kr.silverringo.learning.LearningEntry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Run the learning author's real-rendering check on Android, without a JVM renderer dependency. */
class LearningContrastTest {
    @get:Rule val compose = createComposeRule()

    @Test fun actualWeekButtonKeepsWhiteTextUnderBlackHostStyle() {
        compose.setContent {
            MaterialTheme(typography = Typography) {
                CompositionLocalProvider(LocalTextStyle provides TextStyle(color = Color.Black)) {
                    LearningEntry(onExit = {})
                }
            }
        }
        compose.onNodeWithText("스마트폰 교육").performClick()
        val pixels = compose.onNodeWithText("1주차 · 스마트폰 기본 기능 익히기", useUnmergedTree = true)
            .performScrollTo().captureToImage().toPixelMap()
        var white = 0
        var navy = 0
        for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
            val color = pixels[x, y]
            if (color.red > .9f && color.green > .9f && color.blue > .9f) white++
            if (color.red < .2f && color.green < .2f && color.blue < .4f) navy++
        }
        assertTrue("White label glyphs must render", white > 20)
        assertTrue("Label must remain on a navy button", navy > 20)
    }
}
