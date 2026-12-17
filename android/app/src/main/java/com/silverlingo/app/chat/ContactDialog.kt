package com.silverlingo.app.chat

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private data class Recipient(val name: String, val number: String)

private fun search(context: Context, name: String): List<Recipient> {
    val query = name.filterNot(Char::isWhitespace)
    val found = mutableSetOf<Recipient>()
    val columns = arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER)
    val cursor = context.contentResolver.query(Phone.CONTENT_URI, columns,
        "${Phone.DISPLAY_NAME} LIKE ?",
        arrayOf(query.toList().joinToString("%", prefix = "%", postfix = "%")), Phone.DISPLAY_NAME + " ASC") ?: error("Contacts unavailable")
    cursor.use {
        while (it.moveToNext()) {
            val display = it.getString(0) ?: continue
            if (!display.filterNot(Char::isWhitespace).contains(query, ignoreCase = true)) continue
            val number = it.getString(1) ?: continue
            if (number.matches(Regex("""\+?[0-9 ()-]+""")) && number.any(Char::isDigit))
                found.add(Recipient(display, number))
        }
    }
    return found.sortedByDescending { it.name.filterNot(Char::isWhitespace) == query }
}

@Composable
internal fun ContactDialog(request: ContactRequest, onDismiss: () -> Unit, onOpened: () -> Unit) {
    val context = LocalContext.current
    val sms = request.body != null
    var name by rememberSaveable { mutableStateOf(request.name) }
    var body by rememberSaveable { mutableStateOf(request.body.orEmpty()) }
    var allowed by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) }
    val permission = rememberLauncherForActivityResult(RequestPermission()) { allowed = it }
    var matches by remember(name, allowed) { mutableStateOf<List<Recipient>?>(null) }
    var error by remember(name, allowed) { mutableStateOf("") }
    LaunchedEffect(name, allowed) {
        if (!allowed || name.isBlank()) return@LaunchedEffect
        delay(200)
        matches = withContext(Dispatchers.IO) { runCatching { search(context, name) } }
            .getOrElse { error = "연락처를 읽지 못했어요. 앱 권한을 확인해 주세요."; emptyList() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (sms) "문자 보낼 분을 선택하세요" else "전화할 분을 선택하세요", fontSize = 22.sp) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text(if (sms) "문자 앱에서 내용을 확인하고 직접 전송하세요."
                         else "전화 앱에서 직접 통화 버튼을 눌러 주세요.", fontSize = 17.sp)
                }
                item { OutlinedTextField(name, { name = it }, label = { Text("연락처 이름") }, singleLine = true) }
                if (sms) item {
                    OutlinedTextField(body, { body = it }, label = { Text("문자 내용") }, maxLines = 4)
                }
                when {
                    !allowed -> item {
                        Text("이름으로 찾으려면 연락처 읽기 권한이 필요해요. 연락처는 이 기기에서만 검색해요.")
                        Button(onClick = { permission.launch(Manifest.permission.READ_CONTACTS) }) { Text("연락처 접근 허용") }
                    }
                    error.isNotEmpty() -> item { Text(error, color = MaterialTheme.colorScheme.error) }
                    name.isBlank() -> item { Text("저장한 이름을 입력해 주세요.") }
                    matches == null -> item { Text("연락처를 찾고 있어요.") }
                    matches.isNullOrEmpty() -> item { Text("일치하는 연락처가 없어요. 저장된 이름을 확인해 주세요.") }
                    else -> items(matches.orEmpty()) { person ->
                        Button(onClick = {
                            val intent = if (sms) Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", person.number, null))
                                .putExtra("sms_body", body)
                            else Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", person.number, null))
                            runCatching { context.startActivity(intent) }
                                .onSuccess { onOpened() }
                                .onFailure { error = "앱을 열 수 없어요. 기본 앱 설정을 확인해 주세요." }
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                            Text("${person.name}\n${person.number}", fontSize = 19.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("취소", fontSize = 18.sp) } }
    )
}
