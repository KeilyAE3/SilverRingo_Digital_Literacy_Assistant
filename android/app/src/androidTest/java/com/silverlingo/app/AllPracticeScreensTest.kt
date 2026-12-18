package kr.silverringo.learning

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import kr.silverringo.learning.phone.*
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject

class AllPracticeScreensTest {
    @get:Rule val ui=createComposeRule()
    private fun click(text:String) {
        val button=ui.onNodeWithText(text)
        if(!button.isDisplayed()) button.performScrollTo()
        button.performClick()
    }
    private fun findInList(text:String) {
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
    }
    private fun runWeek(week:Int) {
        val completed=mutableListOf<String>()
        ui.setContent { LearningEntry(onExit={},onResult={completed.add(it)}) }
        click("스마트폰 교육")
        findInList(phoneWeeks[week-1].title)
        click(phoneWeeks[week-1].title)
        val courses=practiceCatalog.filter { it.week==week }
        for((i,course) in courses.withIndex()) {
            findInList(course.title)
            click(course.title)
            repeat(course.steps.lastIndex){click("다음 설명")}
            click("따라 하기 시작")
            repeat(2) { pass ->
                if(pass==1) {
                    assertEquals(i,completed.size)
                    click("연습 화면에서 혼자 하기")
                }
                course.steps.forEach { step ->
                    if(step.input.isNotEmpty()) ui.onNode(hasSetTextAction()).performScrollTo().performTextInput(step.input)
                    ui.onNodeWithTag("practice:${step.action}").performScrollTo().performClick()
                    ui.mainClock.advanceTimeBy(850)
                    ui.waitForIdle()
                }
            }
            ui.onNodeWithText("잘하셨어요!").assertExists()
            assertEquals(i+1,completed.size)
            val result=JSONObject(completed.last())
            assertEquals(course.id,result.getString("lessonId"))
            assertEquals(week,result.getInt("weekId"))
            assertEquals("simulation_final",result.getString("completionEvidence"))
            click("수업 목록으로")
        }
        findInList("이전 목록")
        click("이전 목록")
        val label=phoneWeeks[week-1].title
        findInList(label)
        ui.onNode(hasText(label) and hasText("${courses.size}개 중 ${courses.size}개 완료")).assertExists()
    }
    @Test fun camera() = runWeek(2)
    @Test fun basicChat() = runWeek(3)
    @Test fun advancedChat() = runWeek(4)
    @Test fun videos() = runWeek(5)
}
