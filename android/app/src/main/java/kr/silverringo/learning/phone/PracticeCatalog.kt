package kr.silverringo.learning.phone

internal data class Lesson(
    val week: Int, val id: String, val title: String,
    val explanation: String, val goal: String, val result: String,
    val steps: List<Step>
) {
    val key get() = "smartphone.week$week.$id"
}

internal data class Step(val scene: Scene, val action: String, val guide: String, val input: String = "") {
    fun accepts(tap: String, value: String) =
        tap == action && (input.isEmpty() || value.trim() == input || (scene==Scene.WRITE && value.trim()=="$input!"))
}

internal enum class Scene {
    NORMAL, GROUP_MENU, GROUP_INVITE, ONE_CONFIRM, SEND_PHOTO, PICK_ALBUM, REVEAL, CAMERA, PHOTO, VIDEO, RECORDING, FRONT, ALBUM, VIEW,
    CHATS, ROOM, WRITE, FACES, FACE_CONFIRM, FRIENDS, ADD, INVITE, GROUP, BOTH,
    PLUS, PICTURES, DOCUMENTS, ATTACH, UNKNOWN, OPTIONS, BLOCK, PROFILE, EDIT, PREVIEW,
    HOME, SEARCH, RESULTS, PLAYING, PAUSED, CHANNEL, SUBSCRIBED, AD, DETAILS, SOURCE
}

internal val practiceCatalog: List<Lesson> = cameraLessons + chatLessons + videoLessons

internal fun lesson(week: Int, id: String, title: String, info: String, goal: String, result: String,
                    vararg steps: Step) = Lesson(week, id, title, info, goal, result, steps.toList())
