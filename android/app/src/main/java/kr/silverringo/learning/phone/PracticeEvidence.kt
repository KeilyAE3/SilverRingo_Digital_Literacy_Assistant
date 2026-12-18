package kr.silverringo.learning.phone

const val PRACTICE_DISPLAY = "010-0000-0000"
val PRACTICE_PHONE = PRACTICE_DISPLAY.replace("-", "")
fun volumeEvidence(previous: Int, current: Int): Pair<Boolean, Boolean> = Pair(current > previous, current < previous)
fun settingsPracticePassed(raised: Boolean, lowered: Boolean, fontChoiceConfirmed: Boolean): Boolean = raised && lowered && fontChoiceConfirmed
fun externalPracticePassed(appOpened: Boolean, firstConfirmed: Boolean, secondConfirmed: Boolean): Boolean = appOpened && firstConfirmed && secondConfirmed
