package com.example

import androidx.compose.ui.geometry.Rect
import com.example.ui.components.ViewportAutoPlayController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ViewportAutoPlayControllerTest {

    private val viewport = Rect(left = 0f, top = 100f, right = 1080f, bottom = 1900f)

    @Test
    fun `auto-plays only when video bounds are fully inside viewport`() {
        val controller = ViewportAutoPlayController(initialScreenActive = true)
        controller.viewportBounds = viewport

        // Partially visible at top -> should NOT play
        controller.updateVideoBounds(1L, Rect(0f, 50f, 1080f, 650f))
        assertNull(controller.activeVideoPostId)

        // Partially visible at bottom -> should NOT play
        controller.updateVideoBounds(1L, Rect(0f, 1400f, 1080f, 2000f))
        assertNull(controller.activeVideoPostId)

        // Fully visible inside viewport -> SHOULD auto-play
        controller.updateVideoBounds(1L, Rect(0f, 300f, 1080f, 900f))
        assertEquals(1L, controller.activeVideoPostId)

        // Scrolls partially out of top -> SHOULD pause
        controller.updateVideoBounds(1L, Rect(0f, 90f, 1080f, 690f))
        assertNull(controller.activeVideoPostId)
    }

    @Test
    fun `selects topmost fully visible video and switches when scrolled out`() {
        val controller = ViewportAutoPlayController(initialScreenActive = true)
        controller.viewportBounds = viewport

        controller.updateVideoBounds(10L, Rect(0f, 200f, 1080f, 700f))
        controller.updateVideoBounds(20L, Rect(0f, 1000f, 1080f, 1500f))
        assertEquals(10L, controller.activeVideoPostId)

        // Post 10 scrolls out at top -> Post 20 becomes active
        controller.updateVideoBounds(10L, Rect(0f, 40f, 1080f, 540f))
        assertEquals(20L, controller.activeVideoPostId)

        // Screen becomes inactive (e.g. sheet/modal opens) -> pauses all
        controller.isScreenActive = false
        assertNull(controller.activeVideoPostId)
    }
}
