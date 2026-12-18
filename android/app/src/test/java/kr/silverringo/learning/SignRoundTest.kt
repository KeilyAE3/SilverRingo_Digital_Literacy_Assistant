package kr.silverringo.learning

import org.junit.Test
import org.junit.Assert.*

class SignRoundTest {
    @Test fun mixedRoundsHaveTwoOfEachKindAndStableChoices() {
        repeat(200) { seed ->
            val deck=signDeck(MIXED,15,seed)
            assertEquals(deck,signDeck(MIXED,15,seed))
            assertEquals(6,deck.map { it.answer }.distinct().size)
            QuestionKind.entries.forEach { kind -> assertEquals(2,deck.count { it.kind==kind }) }
            deck.forEach {
                assertEquals(3,it.choices.distinct().size)
                assertTrue(it.answer in it.choices)
            }
        }
    }
    @Test fun retriesAreUnlimitedButDoNotAwardExtraStars() {
        val (a,b)=signDeck(MIXED,15,-150)
        val first=RoundScore().answer(a,a.answer)
        assertEquals(first,first.answer(a,a.answer))
        val wrong=b.choices.first { it!=b.answer }
        val retry=first.next().answer(b,wrong).answer(b,wrong)
        assertEquals(retry,retry.next())
        val fixed=retry.answer(b,b.answer)
        assertEquals(1,fixed.stars)
        assertEquals(1,fixed.longest)
        assertEquals(0,fixed.streak)
        assertEquals(listOf(b.answer),signDeck(REVIEW,15,12,fixed.missed).map { it.answer })
    }
    @Test fun studyRoundsOnlyAskAboutWhatWasJustTaught() {
        repeat(5) { group ->
            val deck=signDeck(group,15,15)
            assertEquals(6,deck.size)
            assertTrue(deck.zipWithNext().none { it.first.answer==it.second.answer })
            repeat(3) { i -> assertEquals(2,deck.count { it.answer==group*3+i }) }
            assertTrue(deck.flatMap { it.choices }.all { it/3==group })
        }
    }
}
