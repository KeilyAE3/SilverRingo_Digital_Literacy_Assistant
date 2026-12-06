package com.silverlingo.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val SilverColorScheme = lightColorScheme(
    primary = NavyPrimary,
    secondary = BlueAction,
    tertiary = AmberAccent,
    onTertiary = NavyPrimary,
    primaryContainer = SoftYellow,
    onPrimaryContainer = NavyPrimary,
    secondaryContainer = SkyContainer,
    onSecondaryContainer = NavyPrimary,
    surfaceVariant = DisabledSurface,
    onSurfaceVariant = TextSecondary,
    outline = TextMuted,
    error = RedAlert,
    background = BackgroundLight,
    surface = CardBg,
    onPrimary = CardBg,
    onSecondary = CardBg,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)
val SilverShapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(20.dp))

@Composable
fun silverButtonColors() = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = CardBg,
    disabledContainerColor = DisabledSurface, disabledContentColor = TextSecondary)

@Composable
fun SilverLingoTheme(
    darkHeader: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = SilverColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            window?.statusBarColor = (if (darkHeader) NavyPrimary else BackgroundLight).toArgb()
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkHeader
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SilverShapes
    ) {
        CompositionLocalProvider(LocalTextStyle provides Typography.bodyLarge, content = content)
    }
}
