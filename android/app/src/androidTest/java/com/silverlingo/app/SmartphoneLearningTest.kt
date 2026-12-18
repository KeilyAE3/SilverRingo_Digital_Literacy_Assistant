package com.silverlingo.app

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Device tests: compile in CI; execute on a connected Android device. */
class SmartphoneLearningTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun mainTabsStayOnLearningRootOnly() {
        compose.onNodeWithText("배우기").performClick()
        compose.onNodeWithText("배우기").assertIsSelected()
        compose.onNodeWithText("홈").assertIsDisplayed()
        compose.onNodeWithText("가이드").assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("스마트폰 교육"))
        compose.onNodeWithText("스마트폰 교육").performClick()
        compose.onNodeWithText("홈").assertDoesNotExist()
        compose.onNodeWithText("배움터").performClick()
        compose.onNodeWithText("홈").performClick()
        compose.onNodeWithText("무엇을\n도와드릴까요?").assertIsDisplayed()
    }

    private fun openWeekOne() {
        compose.onNodeWithText("배우기").performClick()
        compose.onNodeWithText("스마트폰 교육").performClick()
        compose.onNodeWithText("스마트폰 기본 기능 익히기").performScrollTo().performClick()
    }
    @Test fun settingsPersistWithoutChangingKioskProgress() {
        val prefs = compose.activity.getSharedPreferences("sr_learning", Context.MODE_PRIVATE)
        val kioskBefore = prefs.getBoolean("kiosk4_done_1", false)
        val legacyBefore = prefs.getBoolean("done_1", false)
        prefs.edit().remove("smartphone.week1.settings.resume").remove("smartphone.week1.settings.resume.page")
            .remove("smartphone.week1.settings.done").remove("smartphone.week1.settings.result").commit()
        openWeekOne()
        compose.onNodeWithText("밝기·소리·글자 크기").performClick()
        repeat(2) { compose.onNodeWithText("다음 설명").performScrollTo().performClick() }
        compose.onNodeWithText("배웠어요 · 따라 연습으로").performScrollTo().performClick()
        compose.onNodeWithText("가상 화면에서 따라 연습").performScrollTo().performClick()
        compose.onNodeWithText("설정").performScrollTo().performClick()
        compose.onNodeWithContentDescription("화면 밝기").performSemanticsAction(SemanticsActions.SetProgress) { it(70f) }
        compose.onNodeWithText("밝기 확인").performScrollTo().performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("소리 크기 80%").assertExists()
        compose.onNodeWithContentDescription("소리 크기").performSemanticsAction(SemanticsActions.SetProgress) { it(40f) }
        compose.onNodeWithText("소리 확인").performScrollTo().performClick()
        compose.onNodeWithText("따라 연습을 마쳤어요!").assertExists()
        assertFalse(prefs.getBoolean("smartphone.week1.settings.done", false))
        // Guided completion alone must not emit the final course result.
        compose.onNodeWithText("가상 화면에서 최종 실습").performScrollTo().performClick()
        compose.onNodeWithText("설정").performScrollTo().performClick()
        compose.onNodeWithContentDescription("화면 밝기").performSemanticsAction(SemanticsActions.SetProgress) { it(70f) }
        compose.onNodeWithText("밝기 확인").performScrollTo().performClick()
        compose.onNodeWithContentDescription("소리 크기").performSemanticsAction(SemanticsActions.SetProgress) { it(40f) }
        compose.onNodeWithText("소리 확인").performScrollTo().performClick()
        compose.onNodeWithText("교육과 최종 실습을 완료했어요!").assertExists()
        compose.waitUntil { prefs.getBoolean("smartphone.week1.settings.done", false) }
        val result = org.json.JSONObject(prefs.getString("smartphone.week1.settings.result", "{}")!!)
        assertEquals("smartphone", result.getString("topicId"))
        assertEquals(3, result.getInt("courseVersion"))
        assertEquals("simulation_final", result.getString("completionEvidence"))
        assertEquals(kioskBefore, prefs.getBoolean("kiosk4_done_1", false))
        assertEquals(legacyBefore, prefs.getBoolean("done_1", false))
        compose.onNodeWithText("1주차 학습 목록").performScrollTo().performClick()
        compose.onNodeWithText("완료 · 다시 연습하기").assertExists()
    }
    @Test fun cameraCourseRequiresIndependentPractice() {
        fun tap(text:String) {
            val button=compose.onNodeWithText(text)
            if(!button.isDisplayed()) button.performScrollTo()
            button.performClick()
        }
        fun shutter() = compose.onNodeWithContentDescription("사진 찍기").performScrollTo().performClick()
        val prefs = compose.activity.getSharedPreferences("sr_learning", Context.MODE_PRIVATE)
        prefs.edit().remove("smartphone.week2.photo.resume").remove("smartphone.week2.photo.done").commit()
        compose.onNodeWithText("배우기").performClick()
        tap("스마트폰 교육")
        tap("카메라 앱 사용법")
        tap("사진 찍기")
        tap("다음 설명")
        tap("따라 하기 시작")
        compose.onNodeWithTag("practice:사진").performScrollTo()
        compose.onNodeWithContentDescription("사진").onParent().performTouchInput { click(topLeft + androidx.compose.ui.geometry.Offset(12f,12f)) }
        compose.onNodeWithText("한 번 더 해 보세요.").assertExists()
        compose.onNodeWithTag("practice:사진").performScrollTo().performClick()
        compose.mainClock.advanceTimeBy(850)
        shutter()
        compose.mainClock.advanceTimeBy(850)
        assertFalse(prefs.getBoolean("smartphone.week2.photo.done",false))
        tap("연습 화면에서 혼자 하기")
        compose.onNodeWithTag("practice:사진").performScrollTo().performClick()
        compose.mainClock.advanceTimeBy(850)
        compose.activityRule.scenario.recreate()
        shutter()
        compose.mainClock.advanceTimeBy(850)
        compose.waitUntil { prefs.getBoolean("smartphone.week2.photo.done",false) }
        tap("수업 목록으로")
        compose.onNodeWithText("완료 · 다시 연습하기").assertExists()
    }
}
