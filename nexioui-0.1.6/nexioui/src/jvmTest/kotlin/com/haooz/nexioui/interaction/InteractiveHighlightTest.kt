package com.haooz.nexioui.interaction

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class InteractiveHighlightTest {

    @Test
    fun externalPressProgressRemainsLiveAcrossFreezeAndResume() = runBlocking {
        var progress = 0.35f
        var frozen = false
        val highlight = InteractiveHighlight(
            animationScope = this,
            pressProgressOverride = { progress },
            pressFrozen = { frozen },
        )

        // 外部共享手势没有驱动内部按压动画，形变消费者也必须读到外部进度。
        assertEquals(0.35f, highlight.pressProgress)
        progress = 0.8f
        assertEquals(0.8f, highlight.pressProgress)

        frozen = true
        assertEquals(0f, highlight.pressProgress)
        assertEquals(Offset.Zero, highlight.offset)
        progress = 0.2f
        assertEquals(0f, highlight.pressProgress)

        // 冻结只是对外呈现静止态，不能缓存冻结前的进度或丢失外部更新。
        frozen = false
        assertEquals(0.2f, highlight.pressProgress)
        progress = 0f
        assertEquals(0f, highlight.pressProgress)
    }

    @Test
    fun freezingHeldGestureHidesAndRestoresTheLatestDragOffset() = runComposeUiTest {
        var frozen = false
        lateinit var highlight: InteractiveHighlight
        setContent {
            val scope = rememberCoroutineScope()
            highlight = remember(scope) {
                InteractiveHighlight(
                    animationScope = scope,
                    pressFrozen = { frozen },
                )
            }
            Box(
                Modifier.size(200.dp)
                    .testTag("highlight")
                    .then(highlight.gestureModifier),
            )
        }

        val target = onNodeWithTag("highlight")
        val start = Offset(24f, 24f)
        target.performTouchInput { down(start) }
        waitForIdle()
        runOnIdle {
            assertEquals(1f, highlight.pressProgress, 0.001f)
            assertEquals(Offset.Zero, highlight.offset)
        }

        val firstDrag = Offset(72f, 48f)
        target.performTouchInput { moveTo(firstDrag) }
        waitForIdle()
        runOnIdle {
            assertEquals(firstDrag - start, highlight.offset)
            frozen = true
            assertEquals(0f, highlight.pressProgress)
            assertEquals(Offset.Zero, highlight.offset)
        }

        // 不松手继续拖动：截图冻结期间，手势状态仍应跟踪最新位置。
        val latestDrag = Offset(100f, 88f)
        target.performTouchInput { moveTo(latestDrag) }
        waitForIdle()
        runOnIdle {
            assertEquals(0f, highlight.pressProgress)
            assertEquals(Offset.Zero, highlight.offset)
            frozen = false
            assertEquals(1f, highlight.pressProgress, 0.001f)
            assertEquals(latestDrag - start, highlight.offset)
        }

        target.performTouchInput { up() }
        waitForIdle()
        runOnIdle {
            assertEquals(0f, highlight.pressProgress, 0.001f)
            assertEquals(Offset.Zero, highlight.offset)
        }
    }
}
