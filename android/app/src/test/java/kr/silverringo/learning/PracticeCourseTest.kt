package kr.silverringo.learning

import kr.silverringo.learning.phone.*
import org.junit.Assert.*
import org.junit.Test

class PracticeCourseTest {
    @Test fun allWeeksResolveAndKeepWeekOneKeys() {
        val keys=phoneWeeks.flatMap { week -> week.ids.map { "smartphone.week${week.number}.$it" } }
        assertEquals(23,keys.distinct().size)
        assertEquals(listOf("settings","calls","contacts","messages"), phoneWeeks[0].ids)
        assertEquals(keys.drop(4),practiceCatalog.map { it.key })
        assertTrue(practiceCatalog.all { it.steps.size>=2 && it.steps.all { s->s.guide.isNotBlank() } })
    }

    @Test fun guideCannotAwardCompletionAndFinalStartsFresh() {
        for(lesson in practiceCatalog) {
            val last=lesson.steps.lastIndex
            var pos=Progress()
            for(phase in listOf(Phase.TEACH,Phase.GUIDE)) {
                for (step in lesson.steps.indices) {
                    assertEquals(Progress(phase,step),pos)
                    pos=pos.advance(last)
                }
            }
            assertEquals(Progress(Phase.CHOOSE),pos)
            pos=pos.advance(last)
            assertEquals(Progress(Phase.CHOOSE),pos.previous(last))
            for (step in lesson.steps.indices) {
                assertEquals(Progress(Phase.FINAL,step),pos)
                pos=pos.advance(last)
            }
            assertEquals(Phase.DONE,pos.phase)
        }
    }

    @Test fun wrongAttachmentOrLinkDoesNotPass() {
        val files=practiceCatalog.single {it.id=="file"}
        assertFalse(files.steps[2].accepts("사진",""))
        assertFalse(files.steps[3].accepts("회비 내역.pdf",""))
        assertTrue(files.steps[3].accepts("모임 안내.pdf",""))
        val block=practiceCatalog.single {it.id=="block"}
        assertFalse(block.steps.first().accepts("주소",""))
    }

    @Test fun writingAndSearchingRequireInput() {
        val msg=practiceCatalog.single {it.id=="hello"}.steps.last()
        assertFalse(msg.accepts("보내기",""))
        assertTrue(msg.accepts("보내기"," 안녕하세요! "))
        val find=practiceCatalog.single {it.id=="search"}.steps[1]
        assertFalse(find.accepts("검색","낚시"))
        assertTrue(find.accepts("검색","임영웅"))
    }
}
