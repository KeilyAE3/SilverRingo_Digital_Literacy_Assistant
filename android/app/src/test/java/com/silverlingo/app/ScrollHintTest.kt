package com.silverlingo.app

import com.silverlingo.app.service.ScrollHint
import com.silverlingo.app.service.nearestSlider
import org.junit.Assert.*
import org.junit.Test

class ScrollHintTest {
    @Test fun hintFollowsWhereTheListCanMove() {
        assertEquals(ScrollHint.DOWN, ScrollHint.of(canDown = true, canUp = false, lostAbove = null))
        assertEquals(ScrollHint.UP, ScrollHint.of(canDown = false, canUp = true, lostAbove = null))
        // 목록 중간: 짚던 항목이 위로 사라졌으면 위쪽, 아래로 사라졌으면 아래쪽, 모르면 위아래
        assertEquals(ScrollHint.UP, ScrollHint.of(canDown = true, canUp = true, lostAbove = true))
        assertEquals(ScrollHint.DOWN, ScrollHint.of(canDown = true, canUp = true, lostAbove = false))
        assertEquals(ScrollHint.BOTH, ScrollHint.of(canDown = true, canUp = true, lostAbove = null))
        assertEquals(ScrollHint.NONE, ScrollHint.of(canDown = false, canUp = false, lostAbove = true))
    }

    @Test fun ringtoneSliderIsTheClosestOneNearTheLabel() {
        // 음량 화면: 벨소리(y=300) 아래 막대 360, 그다음 미디어 막대 560
        assertEquals(0, nearestSlider(300, 50, listOf(360, 560, 760)))
        assertEquals(1, nearestSlider(500, 50, listOf(360, 540, 760)))
        assertNull(nearestSlider(300, 50, listOf(700, 900)))
    }
}
