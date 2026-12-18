package com.silverlingo.app.service

import android.view.accessibility.AccessibilityNodeInfo

internal enum class SettingsGuide(val key: String, val title: String, vararg val menus: String) {
    FONT("font", "글자 크기", "글자 크기와 스타일", "글자 크기 및 스타일", "글자 크기"),
    SIZE("size", "화면 표시 크기", "화면 크게/작게", "화면 확대", "화면 표시 크기", "디스플레이 크기"),
    BRIGHT("brightness", "밝기", "밝기"),
    SOUND("sound", "소리와 벨소리", "음량", "볼륨"),
    WIFI("wifi", "와이파이 연결", "Wi-Fi", "와이파이"),
    BLUETOOTH("bluetooth", "블루투스 연결", "블루투스", "Bluetooth"),
    TIME("timeout", "화면 자동 꺼짐 시간", "화면 자동 꺼짐 시간", "화면 자동 꺼짐", "화면 시간 제한");

    fun matches(label: String) = menus.any { it.replace(" ", "") == label.replace(" ", "") }

    data class Step(val node: AccessibilityNodeInfo, val message: String, val final: Boolean = false)

    fun step(root: AccessibilityNodeInfo, androidModeIsSilent: Boolean): Step? {
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        fun collect(n: AccessibilityNodeInfo, depth: Int) {
            if (depth > 35 || nodes.size >= 500) return
            if (n.isVisibleToUser) nodes.add(n)
            for (i in 0 until n.childCount) n.getChild(i)?.let { collect(it, depth + 1) }
        }
        collect(root, 0)
        if (this == WIFI || this == BLUETOOTH) return ConnectionTaskGuide.step(this, nodes)
        if (nodes.any { it.isPassword }) return null
        fun AccessibilityNodeInfo.label() = (text ?: contentDescription)?.toString()?.trim().orEmpty()
        fun row(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
            var current = n
            repeat(4) {
                if (current.isClickable && current.isEnabled && current.isVisibleToUser) return current
                current = current.parent ?: return null
            }
            return null
        }
        val labels = nodes.filter { matches(it.label()) }
        val sliders = nodes.filter { it.isEnabled && (it.rangeInfo != null || it.className == "android.widget.SeekBar") }
        if (this == SOUND) {
            val ring = nodes.firstOrNull { it.label() == "벨소리" && row(it) == null }
            val control = sliders.singleOrNull { it.label().contains("벨소리") ||
                (ring != null && it.parent != null && it.parent == ring.parent && sliders.count { s -> s.parent == ring.parent } == 1) }
            if (control != null) return Step(control, "벨소리 막대를 움직여 주세요. 알맞으면 안내 종료를 눌러 주세요.", final = true)
            if (nodes.any { it.label() == "진동" } && nodes.any { it.label() == "무음" }) {
                val sound = nodes.firstOrNull { it.label() == "소리" }
                if (androidModeIsSilent && sound == null) return null
                if (sound != null && androidModeIsSilent) return row(sound)?.let { Step(it, "벨소리를 들으려면 소리를 선택하세요.") }
            }
        }
        if (labels.isEmpty() && this != TIME) return null
        if (this == TIME) {
            val options = nodes.filter { it.label().matches(Regex("[0-9]+ *(초|분)")) && row(it) != null }
            if (options.size >= 2) {
                fun parents(n: AccessibilityNodeInfo) = generateSequence(n) { it.parent }.take(8)
                val list = parents(options.first()).firstOrNull { group ->
                    group != root && options.all { parents(it).contains(group) }
                } ?: return null
                return Step(list, "원하는 시간을 고르세요. 선택하면 목록이 닫혀요.", final = true)
            }
        }
        if (this in listOf(FONT, SIZE, BRIGHT)) {
            val slider = sliders.singleOrNull { matches(it.label()) } ?: sliders.singleOrNull()?.takeIf {
                this == BRIGHT || (labels.any { row(it) == null } && nodes.none { it.label() == "밝기" })
            }
            if (slider != null) return Step(slider, "$title 막대를 움직여 주세요. 편해지면 안내 종료를 눌러 주세요.", final = true)
        }
        return labels.firstNotNullOfOrNull { n -> row(n)?.let { Step(it, "${n.label()} 항목을 눌러 주세요.") } }
    }
}
