package com.silverlingo.app.service

import android.view.accessibility.AccessibilityNodeInfo

/** Only highlight system controls. Never choose a network or device for the user. */
internal object ConnectionTaskGuide {
    private fun normalize(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    internal fun titleMatches(goal: SettingsGuide, label: String) =
        goal.menus.any { normalize(it) == normalize(label) }

    internal fun instruction(wifi: Boolean, enabled: Boolean?, section: String?): String? {
        if (enabled == false) return if (wifi) "와이파이 스위치를 켜 주세요." else "블루투스 스위치를 켜 주세요."
        if (section == null) return null
        return when {
            wifi -> "목록에서 아는 와이파이를 누르세요. 비밀번호는 설정에서 직접 입력하고 연결을 누르세요."
            section == "새 기기 페어링" || section == "새 기기 연결" -> "여기를 눌러 주변 기기를 찾으세요."
            section.startsWith("등록") || section.startsWith("이전에") -> "이미 등록한 기기는 이름을 누르세요. 새 기기는 연결 대기 상태로 바꾸고 아래 목록을 확인하세요."
            else -> "기기를 연결 대기 상태로 바꾸세요. 내 기기 이름을 누르고 상대 기기가 맞는지 확인한 뒤 연결하세요."
        }
    }

    fun step(goal: SettingsGuide, nodes: List<AccessibilityNodeInfo>): SettingsGuide.Step? {
        if (nodes.any { it.isPassword || it.isEditable }) return null
        val wifi = goal == SettingsGuide.WIFI
        fun label(n: AccessibilityNodeInfo) = (n.text ?: n.contentDescription)?.toString()?.trim().orEmpty()
        val headings = if (wifi) listOf("사용 가능한 네트워크", "사용할 수 있는 네트워크", "Wi-Fi 네트워크")
            else listOf("사용 가능한 기기", "연결 가능한 기기", "사용할 수 있는 기기", "새 기기 페어링", "새 기기 연결", "등록된 기기", "등록된 디바이스", "이전에 연결된 기기")
        val title = nodes.firstOrNull { titleMatches(goal, label(it)) && !it.isClickable }
        val section = headings.firstNotNullOfOrNull { heading ->
            nodes.firstOrNull { label(it) == heading && (!it.isClickable || heading.startsWith("새 기기")) }
        }
        val switches = nodes.filter { it.isCheckable && it.className?.toString()?.contains("Switch") == true }
        val offLabels = setOf("사용 안 함", "사용 안함", "꺼짐")
        val toggle = switches.singleOrNull { control ->
            control.isEnabled && (titleMatches(goal, label(control)) ||
                (switches.size == 1 && (label(control) in offLabels ||
                    (label(control).isBlank() && nodes.any { label(it) in offLabels }))))
        }
        val pairing = !wifi && section != null && label(section).startsWith("새 기기")
        if (title == null && !pairing) return null
        val heading = section?.let(::label)
        val message = instruction(wifi, toggle?.isChecked, heading) ?: return null
        if (toggle != null && !toggle.isChecked) return SettingsGuide.Step(toggle, message)
        return SettingsGuide.Step(section ?: return null, message, final = !pairing)
    }
}
