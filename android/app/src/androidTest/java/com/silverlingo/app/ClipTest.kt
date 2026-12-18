package kr.silverringo.learning
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import kr.silverringo.learning.phone.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.Rule

class ClipTest {
    @get:Rule val ui=createComposeRule()
    @Test fun recordedKeysSupportCorrectionAndCall() {
        val state = mutableStateOf(PhoneState(PhoneLesson.CALLS, stage=1))
        ui.setContent { DialPad(state.value) { state.value=reducePhone(state.value, it) } }
        fun tap(key:String) = ui.onNodeWithContentDescription(key).performClick()
        tap("2")
        tap("전화 걸기")
        assertEquals(1, state.value.stage)
        tap("지우기")
        PRACTICE_PHONE.forEach { tap(it.toString()) }
        tap("전화 걸기")
        assertEquals(2, state.value.stage)
    }

    @Test fun clipsPlayStopAndReplay() {
        val clips=PhoneLesson.entries.flatMap{ teachingCards(it) }.mapNotNull{ it.demo } +
            practiceCatalog.flatMap{it.steps}.mapNotNull{it.example()?.demo}
        assertEquals(Demo.entries.toSet(),clips.toSet())
        val state=mutableStateOf(clips.first())
        ui.setContent { LessonExample(Example(state.value.frames.first(),state.value),"보기") }
        for(clip in clips.distinct()) {
            ui.runOnIdle { state.value=clip }
            ui.onNodeWithText("움직임 보기").performClick()
            ui.onNodeWithText("멈추기").performClick()
            ui.onNodeWithContentDescription("보기").assertExists()
            ui.onNodeWithText("움직임 보기").performClick()
            for(i in clip.frames.indices) {
                ui.onNodeWithContentDescription("보기 (${i+1}/${clip.frames.size})").assertExists()
                ui.mainClock.advanceTimeBy(1400)
            }
            ui.onNodeWithText("움직임 보기").assertExists()
        }
    }
}
