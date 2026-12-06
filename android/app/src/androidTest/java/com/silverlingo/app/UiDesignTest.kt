package com.silverlingo.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.espresso.Espresso
import com.silverlingo.app.chat.ChatScreen
import com.silverlingo.app.data.UserProfile
import com.silverlingo.app.service.FloatingWidgetContent
import com.silverlingo.app.ui.screens.*
import com.silverlingo.app.ui.theme.SilverLingoTheme
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Rendered UI checks. Every network request stays on a local mock socket. */
class UiDesignTest {
    @get:Rule val compose = createComposeRule()

    private fun snapshot(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.waitForIdle(500, 5000)
        val label = InstrumentationRegistry.getArguments().getString("reviewProfile", "normal")
        require(label.matches(Regex("[A-Za-z0-9_-]+")) && name.matches(Regex("[A-Za-z0-9_-]+")))
        // Gradle removes the test app after the run; keep only these test screenshots outside its data.
        fun shell(command: String) = android.os.ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand(command)).use { it.bufferedReader().readText() }
        shell("mkdir -p /sdcard/Download/silver-ringo-ui-renders")
        val path = "/sdcard/Download/silver-ringo-ui-renders/$label-$name.png"
        shell("screencap -p $path")
        check((shell("stat -c %s $path").trim().toLongOrNull() ?: 0) > 1000) { "Screenshot was not saved" }
    }

    @Test fun homeLearningAndGuideRemainReadableAndNavigable() {
        compose.setContent { SilverLingoTheme { SilverRingoApp(chatServerUrl = "") } }
        compose.onNodeWithContentDescription("링고 도우미 마스코트").assertExists()
        snapshot("home")
        compose.onAllNodesWithText("IT 기능 배우기")[0].performScrollTo().performClick()
        compose.onNodeWithText("스마트폰 교육").assertIsDisplayed()
        snapshot("learning-hub")
        compose.onNodeWithText("스마트폰 교육").performClick()
        compose.onNodeWithText("1주차 · 스마트폰 기본 기능 익히기").performScrollTo()
        snapshot("phone-weeks")
        compose.onNodeWithText("1주차 · 스마트폰 기본 기능 익히기").performClick()
        compose.onNodeWithText("밝기·소리·글자 크기").performScrollTo().performClick()
        compose.onNodeWithText("다음 설명").performScrollTo().assertIsDisplayed()
        snapshot("phone-teaching")
        repeat(4) { Espresso.pressBack() }
        compose.onAllNodesWithText("생활 가이드")[0].performScrollTo().performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("병원 안심 당일 접수"))
        compose.onNodeWithText("병원 안심 당일 접수").assertIsDisplayed()
        snapshot("guide")
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("모든 앱 도우미"))
        compose.onNodeWithText("모든 앱 도우미").assertIsDisplayed()
        snapshot("universal-guide-entry")
        compose.onNodeWithText("홈으로 돌아가기").performClick()
        compose.onNodeWithText("AI 도우미와 대화하기").performScrollTo().assertIsDisplayed()
    }

    @Test fun profilePermissionAndFloatingPresentationFitWithoutChangingSettings() {
        var screen by mutableStateOf("profile")
        var expanded by mutableStateOf(true)
        var universal by mutableStateOf(false)
        var explainClicks = 0
        val prompt = AppLaunchPrompt("병원 안심 당일 접수", "똑닥", "com.bbros.sayup", "https://www.ddocdoc.com/", "ddocdoc")
        compose.setContent { SilverLingoTheme {
            when (screen) {
                "profile" -> UserProfileDialog(UserProfile(), onDismiss = { screen = "permission" }, onSave = {})
                "permission" -> PermissionRequiredDialog(prompt, false, false, onDismiss = { screen = "floating" },
                    onRequestOverlayPermission = {}, onRequestAccessibilityPermission = {}, onLaunchAppAnyway = {}, onContinueWeb = {})
                else -> Surface { Box(Modifier.fillMaxSize().padding(24.dp)) {
                    FloatingWidgetContent(expanded, isUniversal = universal,
                        onToggle = { if (universal) explainClicks++ else expanded = !expanded }, onSizeChanged = {},
                        onDragStart = {}, onDrag = { _, _ -> }, onDragEnd = {})
                } }
            }
        } }
        compose.onNodeWithText("성함 (이름)").performClick().performTextInput("화면 검수")
        snapshot("profile-keyboard")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("취소").performScrollTo().performClick()
        snapshot("permissions")
        Espresso.pressBack()
        snapshot("floating")
        compose.onNodeWithContentDescription("동행 도우미 접기").performClick()
        compose.onNodeWithContentDescription("동행 도우미 펼치기").assertExists()
        snapshot("floating-folded")
        compose.runOnIdle { expanded = true; universal = true }
        compose.onNodeWithContentDescription("현재 화면 버튼 설명 듣기").performClick()
        compose.runOnIdle { assertEquals(1, explainClicks) }
        compose.onNodeWithText("모르는 버튼이 있나요?").assertIsDisplayed()
        snapshot("universal-floating")
    }

    @Test fun longChatLoadingShortcutAndKeyboardFit() {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 20_000
            val release = CountDownLatch(1)
            val worker = Thread {
                try {
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val stream = socket.getInputStream()
                        val headers = StringBuilder()
                        while (!headers.endsWith("\r\n\r\n")) {
                            val next = stream.read()
                            if (next == -1) return@Thread
                            headers.append(next.toChar())
                        }
                        val length = Regex("Content-Length: (\\d+)", RegexOption.IGNORE_CASE).find(headers)!!.groupValues[1].toInt()
                        repeat(length) { stream.read() }
                        release.await(15, TimeUnit.SECONDS)
                        val json = JSONObject("""{"sources":[{"id":"course:kiosk:level:4","category":"learning","status":"prototype"}],"suggested_actions":[{"id":"open_kiosk_course","type":"navigate","target":"learning.kiosk","label":"ignored"}],"request_id":"ui-mock"}""")
                            .put("reply", "키오스크에서 카드 결제를 연습할 수 있어요.\n" + "화면의 안내를 읽고 한 단계씩 눌러 주세요.\n".repeat(18)).toString().toByteArray(Charsets.UTF_8)
                        socket.getOutputStream().apply {
                            write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${json.size}\r\nConnection: close\r\n\r\n".toByteArray())
                            write(json)
                        }
                    }
                } catch (error: java.net.SocketException) { if (!server.isClosed) throw error }
            }.apply { isDaemon = true; start() }
            try {
                var clicked = false
                compose.setContent { SilverLingoTheme { ChatScreen(onExit = {}, serverUrl = "http://127.0.0.1:${server.localPort}", onAction = { clicked = true }) } }
                compose.onNodeWithText("질문 입력").performClick().performTextInput("키오스크 카드 결제")
                snapshot("chat-input-keyboard")
                compose.onNodeWithText("보내기").assertIsDisplayed().performClick()
                compose.onNodeWithText("답변을 기다리고 있어요.").assertExists()
                snapshot("chat-loading")
                release.countDown()
                compose.waitUntil(10_000) { compose.onAllNodesWithText("키오스크 배우기 열기").fetchSemanticsNodes().isNotEmpty() }
                Espresso.closeSoftKeyboard()
                compose.onNodeWithText("키오스크 배우기 열기").performScrollTo().assertIsDisplayed()
                snapshot("chat-long-answer")
                compose.onNodeWithText("키오스크 배우기 열기").performClick()
                compose.runOnIdle { assertTrue(clicked) }
                compose.onNodeWithText("질문 입력").performClick().performTextInput("다음 질문")
                compose.onNodeWithText("보내기").assertIsDisplayed().assertIsEnabled()
                snapshot("chat-keyboard")
            } finally { release.countDown(); server.close(); worker.join(1_000) }
        }
    }
}
