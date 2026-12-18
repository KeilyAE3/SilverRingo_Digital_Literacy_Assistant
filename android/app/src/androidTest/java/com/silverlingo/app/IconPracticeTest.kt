package kr.silverringo.learning

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test

class IconPracticeTest {
    @get:Rule val ui=createComposeRule()
    private fun choose(n:Int)=ui.onNodeWithTag("choice:$n").performScrollTo().performClick()
    private fun click(text:String)=ui.onNodeWithText(text).performScrollTo().performClick()

    @Test fun mixedRoundAndReview() {
        ui.setContent { LearningTheme { IconCourse(true,42) {} } }
        val deck=signDeck(MIXED,15,42)
        deck.forEachIndexed { i,q ->
            if(i==1) {
                choose(q.choices.first { it!=q.answer })
                ui.onNodeWithText("다시 골라 보세요",substring=true).assertExists()
                ui.onNodeWithText("다음 문제").assertDoesNotExist()
            }
            choose(q.answer)
            click(if(i==deck.lastIndex) "결과 보기" else "다음 문제")
        }
        ui.onNodeWithText("한 번에 맞힌 문제  5개").assertExists()
        click("헷갈린 기호 1개 다시 풀기")
        choose(deck[1].answer)
        click("결과 보기")
        ui.onNodeWithText("한 번에 맞힌 문제  1개").assertExists()
        ui.onNodeWithText("헷갈린 기호",substring=true).assertDoesNotExist()
        click("퀴즈 목록")
        ui.onNodeWithText("최고 기록  별 5개").assertExists()
    }
    @Test fun learnBeforePlaying() {
        ui.setContent { LearningTheme { IconCourse {} } }
        click("메뉴 · 검색 · 설정")
        ui.onNodeWithText("가로줄 세 개").assertExists()
        click("다음 기호")
        click("다음 기호")
        click("배운 기호로 퀴즈 풀기")
        repeat(3) { ui.onNodeWithTag("choice:$it").assertExists() }
    }
}
