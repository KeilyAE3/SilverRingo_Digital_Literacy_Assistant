package kr.silverringo.learning.phone

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.silverringo.learning.phone.Scene.*

@Composable
private fun caption(s: String) = Text(s, color=Ink, fontSize=21.sp)

// Only operations absent from the recording need stand-alone controls.
@Composable
internal fun PracticeFrame.Chat() {
    when (scene) {
        ADD -> {
            caption("친구 추가")
            button("연락처로 추가")
            button("ID로 추가")
        }
        INVITE -> { field("친구 아이디"); button("검색",color=Gold) }
        OPTIONS -> { caption("연습 친구"); button("친구 추가",color=Gold); button("취소") }
        DOCUMENTS -> { caption("파일"); button("회비 내역.pdf"); button("모임 안내.pdf") }
        UNKNOWN -> {
            caption("모르는 사람")
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                button("친구 추가",Modifier.weight(1f));button("차단",Modifier.weight(1f))
            }
            button("주소",text="택배가 반송됩니다.\n아래 주소를 눌러 주세요.\nparcel.invalid",ink=Color(0xff074880))
        }
        BLOCK -> {
            caption("이 사람을 차단할까요?")
            button("차단하기",color=Gold)
            button("취소")
        }
        ATTACH -> { caption("모임 안내.pdf"); button("전송", color=Gold) }
        else -> error("Missing chat capture for $scene")
    }
}
