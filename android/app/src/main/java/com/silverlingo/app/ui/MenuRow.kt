package com.silverlingo.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.silverlingo.app.R

@Composable
internal fun MenuRow(title: String, subtitle: String, icon: Int, click: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val art = ImageBitmap.imageResource(R.drawable.menu_art)
    Surface(onClick = click, shape = MaterialTheme.shapes.medium, color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Canvas(Modifier.size(56.dp)) {
                val w = art.width / 3
                val h = art.height / 3
                drawImage(art, srcOffset = IntOffset(icon%3*w, icon/3*h), srcSize = IntSize(w,h),
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()))
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 20.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
                if (subtitle.isNotEmpty()) Text(subtitle, fontSize = 16.sp, lineHeight = 23.sp, color = colors.onSurfaceVariant)
            }
            Text("›", fontSize = 30.sp, color = colors.onSurfaceVariant)
        }
    }
}
