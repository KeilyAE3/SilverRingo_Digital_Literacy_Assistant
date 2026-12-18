package kr.silverringo.learning

import kotlin.random.Random

internal enum class QuestionKind { MEANING, SYMBOL, SITUATION }
internal data class Question(val answer:Int, val kind:QuestionKind, val choices:List<Int>)

internal const val MIXED = -1
internal const val REVIEW = -2
internal const val SET_SIZE = 3

/** A seed keeps the same questions and answer order across activity recreation. */
internal fun signDeck(group:Int, size:Int, seed:Int, review:List<Int> = emptyList()): List<Question> {
    val random = Random(seed)
    val all = (0 until size).toList()
    val pool = if (group >= 0) all.drop(group * SET_SIZE).take(SET_SIZE) else all
    val targets = when (group) {
        REVIEW -> review.distinct().shuffled(random)
        MIXED -> pool.shuffled(random).take(6)
        else -> {
            val first = pool.shuffled(random)
            val second = pool.shuffled(random).toMutableList()
            if (second.first() == first.last()) second.add(second.removeAt(0))
            first + second
        }
    }
    return targets.mapIndexed { i, answer ->
        val kind = if(group>=0 && i<SET_SIZE) QuestionKind.MEANING
            else if(group>=0) if(i%2==1) QuestionKind.SYMBOL else QuestionKind.SITUATION
            else QuestionKind.entries[(i+randomOffset(seed)) % 3]
        val choices = ((pool - answer).shuffled(random).take(2) + answer).shuffled(random)
        Question(answer, kind, choices)
    }
}

private fun randomOffset(seed:Int) = (seed ushr 1) % 3

internal data class RoundScore(
    val index:Int=0, val stars:Int=0, val streak:Int=0, val longest:Int=0,
    val picked:Int=-1, val solved:Boolean=false, val missed:List<Int> = emptyList()
) {
    fun answer(question:Question, choice:Int):RoundScore {
        if (solved || choice !in question.choices) return this
        if (choice != question.answer) return copy(picked=choice,streak=0,
            missed=(missed+question.answer).distinct())
        val first = picked < 0
        val run = if(first) streak + 1 else 0
        return copy(picked=choice,solved=true,stars=stars+if(first) 1 else 0,
            streak=run,longest=maxOf(longest,run))
    }

    fun next() = if(solved) copy(index=index+1,picked=-1,solved=false) else this
}
