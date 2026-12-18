package kr.silverringo.learning

import org.junit.Assert.*
import org.junit.Test

class LearningResultTest {
    @Test fun completionIsBoundToLaunchedLessonAndMode() {
        assertEquals(1, completedLesson("""{"topicId":"kiosk","courseVersion":4,"levelId":1,"passed":true,"mode":"learn"}""", 1))
        assertEquals(5, completedLesson("""{"topicId":"kiosk","courseVersion":4,"levelId":5,"passed":true,"mode":"test"}""", 5))
        for (text in listOf(
            """{"topicId":"kiosk","courseVersion":4,"levelId":2,"passed":true,"mode":"learn"}""",
            """{"topicId":"kiosk","courseVersion":4,"levelId":1,"passed":false,"mode":"learn"}""",
            """{"topicId":"kiosk","courseVersion":4,"levelId":1,"passed":true,"mode":"free"}""",
            """{"topicId":"kiosk","courseVersion":4,"levelId":1,"passed":true}""", """{"topicId":"kiosk","courseVersion":3,"levelId":1,"passed":true,"mode":"learn"}""",
            """{"topicId":"smartphone","courseVersion":4,"levelId":1,"passed":true,"mode":"learn"}""", "not json"
        )) assertNull(completedLesson(text, 1))
    }
}
