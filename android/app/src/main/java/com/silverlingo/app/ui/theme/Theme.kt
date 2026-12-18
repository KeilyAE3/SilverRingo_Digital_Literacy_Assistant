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

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Mode = compositionLocalOf { "시스템 설정" }
private val Change = compositionLocalOf<(String)->Unit> { {} }

@Composable
fun ModePicker() {
    listOf("시스템 설정", "일반 모드", "다크 모드").forEach { name ->
        val change = Change.current
        androidx.compose.material3.NavigationDrawerItem(
            label = { androidx.compose.material3.Text(name) },
            selected = Mode.current == name, onClick = { change(name) })
    }
}

val SilverColorScheme = lightColorScheme(
    primary = Color(0xFF365F91), outlineVariant = Color(0xFFDCE2EA),
    secondary = BlueAction,
    tertiary = AmberAccent,
    onTertiary = NavyPrimary,
    primaryContainer = SoftYellow,
    onPrimaryContainer = NavyPrimary,
    secondaryContainer = Color(0xFFE1EDFA),
    onSecondaryContainer = NavyPrimary,
    surfaceVariant = DisabledSurface,
    onSurfaceVariant = TextSecondary,
    outline = TextMuted,
    error = RedAlert,
    background = Color(0xFFF7F8FA),
    surface = CardBg,
    onPrimary = CardBg,
    onSecondary = CardBg,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)
val SilverShapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(20.dp))

@Composable
fun silverButtonColors() = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
    disabledContainerColor = DisabledSurface, disabledContentColor = TextSecondary)

@Composable
fun SilverLingoTheme(
    darkHeader: Boolean = false,
    content: @Composable () -> Unit
) {
    val prefs = LocalContext.current.getSharedPreferences("appearance", 0)
    var mode by remember { mutableStateOf(prefs.getString("mode", null) ?: "시스템 설정") }
    val dark = when(mode) {
        "일반 모드" -> false
        "다크 모드" -> true
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    val colorScheme = if (!dark) SilverColorScheme else androidx.compose.material3.darkColorScheme(
        primary = Color(0xFFA8D3FF), onPrimary = Color(0xFF112B49),
        background = Color(0xFF171C28), surface = Color(0xFF272F3E),
        surfaceContainer = Color(0xFF272F3E), surfaceContainerHigh = Color(0xFF303A4D),
        onBackground = Color(0xFFF1F4F8), onSurface = Color(0xFFF1F4F8),
        onSurfaceVariant = Color(0xFFCAD5E4), outlineVariant = Color(0xFF49586E),
        secondaryContainer = Color(0xFF344760), onSecondaryContainer = Color.White
    )
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            window?.statusBarColor = colorScheme.background.toArgb()
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !dark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SilverShapes
    ) {
        CompositionLocalProvider(Mode provides mode, Change provides { name: String ->
            mode = name
            prefs.edit().putString("mode", name).apply()
        }, LocalTextStyle provides Typography.bodyLarge, content = content)
    }
}
