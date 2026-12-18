package kr.silverringo.learning.phone

import android.app.Activity
import android.content.Intent
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kr.silverringo.learning.phone.Scene.*

@Composable
internal fun PracticeFrame.Camera() {
    Row(Modifier.fillMaxWidth()) { symbol("뒤로", Icons.AutoMirrored.Filled.ArrowBack) }
    Picture(modifier=Modifier.fillMaxWidth().aspectRatio(1f))
}

// Only Android's confirmed capture result counts; no gallery access or upload.
@Composable
internal fun RealCamera(movie: Boolean, onSuccess: () -> Unit) {
    var note by remember { mutableStateOf("") }
    val cancelled = "촬영을 마치지 않았어요. 다시 해볼까요?"
    val photo = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) {
        if (it != null && it.width > 0) onSuccess() else note=cancelled
    }
    val video = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode==Activity.RESULT_OK && it.data?.data!=null) onSuccess() else note=cancelled
    }
    Text("실제 카메라가 열려요. 찍은 뒤 확인을 누르세요. 촬영한 내용이 휴대폰에 남을 수 있어요.",fontSize=19.sp)
    PhoneButton(if(movie) "내 카메라로 동영상 찍기" else "내 카메라로 사진 찍기") {
        try {
            if(movie) video.launch(Intent(MediaStore.ACTION_VIDEO_CAPTURE)) else photo.launch(null)
        } catch (_: android.content.ActivityNotFoundException) {
            note="카메라를 열 수 없어요. 연습 화면을 이용해 주세요."
        } catch (_: SecurityException) {
            note="카메라를 사용할 수 없어요. 연습 화면을 이용해 주세요."
        }
    }
    if(note.isNotEmpty()) Text(note,fontSize=20.sp)
}
