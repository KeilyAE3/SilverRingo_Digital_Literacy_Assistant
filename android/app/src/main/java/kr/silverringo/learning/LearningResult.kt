package kr.silverringo.learning

import org.json.JSONObject

/** Only a successful guided/test result for the launched lesson advances progress. */
internal fun completedLesson(text: String, launchedLevel: Int): Int? = runCatching {
    val result = JSONObject(text)
    val id = result.getInt("levelId")
    id.takeIf {
        id == launchedLevel && id in 1..5 && result.optString("topicId") == "kiosk" &&
            result.optInt("courseVersion") == 4 && result.getBoolean("passed") &&
            result.getString("mode") in setOf("learn", "test")
    }
}.getOrNull()
