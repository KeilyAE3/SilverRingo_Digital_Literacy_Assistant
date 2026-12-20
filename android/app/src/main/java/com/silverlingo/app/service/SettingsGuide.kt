package com.silverlingo.app.service

import android.graphics.Rect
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
            // 음량 화면은 "벨소리" 글자와 막대가 같은 묶음이 아닐 수 있어 위치(가장 가까운 막대)로 찾음 (대화 94)
            // 소리 및 진동 화면의 [벨소리](벨소리 고르기 메뉴)는 막대가 2개 이상인 음량 화면에서만 기준으로 씀
            val rings = nodes.filter { it.label() == "벨소리" && (row(it) == null || sliders.size >= 2) }
            fun centerY(n: AccessibilityNodeInfo) = Rect().also { n.getBoundsInScreen(it) }.let { it.centerY() to it.height() }
            val control = sliders.firstOrNull { it.label().contains("벨소리") } ?: rings.firstNotNullOfOrNull { ring ->
                val (y, h) = centerY(ring)
                nearestSlider(y, h, sliders.map { centerY(it).first })?.let { sliders[it] }
            }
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
            } ?: if (this == BRIGHT) labels.firstNotNullOfOrNull { label ->
                // 막대가 여럿인 기종: "밝기" 글자에 가장 가까운 막대 (대화 94)
                fun y(n: AccessibilityNodeInfo) = Rect().also { n.getBoundsInScreen(it) }
                val r = y(label)
                nearestSlider(r.centerY(), r.height(), sliders.map { y(it).centerY() })?.let { sliders[it] }
            } else null
            if (slider != null) return Step(slider, "$title 막대를 움직여 주세요. 편해지면 안내 종료를 눌러 주세요.", final = true)
        }
        return labels.firstNotNullOfOrNull { n -> row(n)?.let { Step(it, "${n.label()} 항목을 눌러 주세요.") } }
    }
}

/** 글자(가운데 y, 높이) 기준 위아래 글자 높이 3배 안에서 가장 가까운 막대 번호 */
internal fun nearestSlider(labelY: Int, labelHeight: Int, sliderYs: List<Int>): Int? =
    sliderYs.indices.filter { kotlin.math.abs(sliderYs[it] - labelY) <= labelHeight * 3 }
        .minByOrNull { kotlin.math.abs(sliderYs[it] - labelY) }

/**
 * 설정 안내 대상이 안 보일 때 안내 문구 (대화 94).
 * 예전엔 이유와 상관없이 "아래쪽" 고정 → 화면이 실제로 그쪽으로 움직일 수 있는지로 고름
 */
internal enum class ScrollHint(val text: String, val speech: String) {
    DOWN("↓  아래쪽을 살펴보세요\n손가락을 위로 밀어 주세요", "항목이 보이지 않아요. 손가락을 위로 밀어 아래쪽을 살펴보세요."),
    UP("↑  위쪽을 살펴보세요\n손가락을 아래로 밀어 주세요", "항목을 지나쳤어요. 손가락을 아래로 밀어 위쪽을 살펴보세요."),
    BOTH("↕  위아래를 살펴보세요\n화면을 천천히 밀어 주세요", "항목이 보이지 않아요. 화면을 위아래로 천천히 밀어 찾아보세요."),
    NONE("이 화면에서는 찾지 못했어요\n뒤로 가기를 눌러 주세요", "이 화면에서는 찾는 항목이 보이지 않아요. 뒤로 가기를 눌러 앞 화면을 확인해 주세요.");

    companion object {
        /** [lostAbove]: 방금까지 짚던 대상이 화면 위쪽에서 사라졌으면 true, 아래쪽이면 false, 모르면 null */
        fun of(canDown: Boolean, canUp: Boolean, lostAbove: Boolean?): ScrollHint = when {
            canDown && canUp -> when (lostAbove) { true -> UP; false -> DOWN; null -> BOTH }
            canDown -> DOWN
            canUp -> UP
            else -> NONE
        }

        /** 화면에서 가장 큰 스크롤 목록이 아래(앞)·위(뒤)로 더 움직일 수 있는지 */
        fun scrollAbility(root: AccessibilityNodeInfo): Pair<Boolean, Boolean> {
            var best: AccessibilityNodeInfo? = null
            var bestArea = 0
            val rect = Rect()
            fun visit(n: AccessibilityNodeInfo, depth: Int) {
                if (depth > 35 || !n.isVisibleToUser) return
                if (n.isScrollable) {
                    n.getBoundsInScreen(rect)
                    val area = rect.width() * rect.height()
                    if (area > bestArea) { best = n; bestArea = area }
                }
                for (i in 0 until n.childCount) n.getChild(i)?.let { visit(it, depth + 1) }
            }
            visit(root, 0)
            val actions = best?.actionList ?: return false to false
            val down = actions.any { it.id == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD }
            val up = actions.any { it.id == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD }
            return down to up
        }
    }
}
