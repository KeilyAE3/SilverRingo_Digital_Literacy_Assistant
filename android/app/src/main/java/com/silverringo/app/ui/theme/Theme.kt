package com.silverringo.app.ui.theme

import androidx.compose.runtime.Composable
import com.silverlingo.app.ui.theme.SilverLingoTheme

@Composable
fun SilverRingoTheme(content: @Composable () -> Unit) = SilverLingoTheme(darkHeader = true, content = content)
