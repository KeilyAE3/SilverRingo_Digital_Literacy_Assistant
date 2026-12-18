package kr.silverringo.learning.phone

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp

@Composable
internal fun PracticeFrame.Videos() {
    // The recording shows the upload age under the search result.
    RecordedScreen(Screen.RESULT, "신곡 모음 · 영웅님건행 · 2개월 전", false)
    Text("영웅님건행 · 2개월 전", fontSize=22.sp, color=Ink)
    button("닫기",color=Sky)
}
