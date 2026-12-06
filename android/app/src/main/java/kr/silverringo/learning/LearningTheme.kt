package kr.silverringo.learning

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/** Scope to C: host typography had explicit black text, overriding button content colors. */
@Composable
internal fun LearningTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = com.silverlingo.app.ui.theme.SilverColorScheme,
        typography = com.silverlingo.app.ui.theme.Typography,
        shapes = com.silverlingo.app.ui.theme.SilverShapes,
    ) {
        // Replaces (rather than merges) a host LocalTextStyle that may fix black text.
        CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyLarge) {
            Surface(color = MaterialTheme.colorScheme.background, content = content)
        }
    }
}


@Composable
internal fun learningButtonColors() = com.silverlingo.app.ui.theme.silverButtonColors()
