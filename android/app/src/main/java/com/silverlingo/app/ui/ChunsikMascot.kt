package com.silverlingo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.silverlingo.app.R

/** Original team asset, fitted without cropping or changing the character. */
@Composable
fun ChunsikMascot(modifier: Modifier = Modifier, description: String? = "춘식이 도우미 마스코트") {
    Image(painterResource(R.drawable.chunsik_mascot), description, modifier, contentScale = ContentScale.Fit)
}
