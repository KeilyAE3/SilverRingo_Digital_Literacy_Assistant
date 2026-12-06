package com.silverlingo.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.silverlingo.app.ui.theme.*
import org.junit.Assert.*
import org.junit.Test

class UiPaletteTest {
    @Test fun importantTextPairsMeetReadableContrast() {
        for ((foreground, background) in listOf(CardBg to NavyPrimary, NavyPrimary to CardBg,
            TextPrimary to BackgroundLight, TextSecondary to DisabledSurface, NavyPrimary to SoftYellow,
            BlueAction to CardBg, CardBg to GreenSuccess, CardBg to RedAlert, AmberAccent to NavyPrimary)) {
            val a = foreground.luminance()
            val b = background.luminance()
            assertTrue("Text contrast must be at least 4.5:1", (maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 4.5f)
        }
    }

    @Test fun typographyInheritsItsContainerTextColor() {
        for (style in listOf(Typography.headlineLarge, Typography.headlineMedium, Typography.titleLarge,
            Typography.bodyLarge, Typography.bodyMedium, Typography.labelLarge)) {
            assertEquals(Color.Unspecified, style.color)
        }
    }
}
