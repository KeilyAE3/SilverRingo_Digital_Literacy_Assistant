package com.silverlingo.app.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SearchDialog(request: SearchRequest, onDismiss: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val copyOnly = request.target == SearchTarget.COPY
    var query by rememberSaveable { mutableStateOf(request.query) }
    var error by rememberSaveable { mutableStateOf("") }

    fun copy() {
        runCatching {
            context.getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("Silver Ringo", query))
        }.onSuccess {
            if (android.os.Build.VERSION.SDK_INT < 33)
                Toast.makeText(context, "복사했어요. 입력칸을 길게 눌러 붙여넣으세요.", Toast.LENGTH_LONG).show()
            onDone()
        }.onFailure { error = "복사할 수 없어요." }
    }

    fun search() {
        val uri = Uri.parse(request.copy(query = query.trim()).link())
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(request.target.app))
        }.recoverCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }.onSuccess { onDone() }
            .onFailure { error = "검색 화면을 열 수 없어요. 검색어를 복사해 주세요." }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(request.target.title, fontSize = 24.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (copyOnly) "복사한 뒤 입력칸을 길게 눌러 붙여넣으세요."
                    else "검색할 내용을 확인해 주세요. 앱이 없으면 웹에서 열어요.", fontSize = 18.sp)
                OutlinedTextField(query, { query = it }, maxLines = 4,
                    label = { Text(if (copyOnly) "복사할 내용" else "검색어") },
                    textStyle = LocalTextStyle.current.copy(fontSize = 20.sp))
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                if (!copyOnly) OutlinedButton(onClick = ::copy, enabled = query.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("검색어 복사", fontSize = 18.sp)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소", fontSize = 18.sp) } },
        confirmButton = {
            Button(onClick = { if (copyOnly) copy() else search() }, enabled = query.isNotBlank(),
                modifier = Modifier.heightIn(min = 52.dp)) {
                Text(if (copyOnly) "복사하기" else "검색하기", fontSize = 18.sp)
            }
        }
    )
}
