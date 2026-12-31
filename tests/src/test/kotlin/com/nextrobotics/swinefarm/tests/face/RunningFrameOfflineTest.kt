package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Chờ khung xanh "đang chạy" mất đi khi tắt pipeline, trên trang tự viết gỡ khung giữa lúc test đang đọc. */
class RunningFrameOfflineTest {
    @Test
    @DisplayName("Khung mất giữa lúc đọc chữ, màu: chờ bằng runningFrame báo sai là khung chưa mất, chờ bằng showsRunning thì đúng")
    fun waitsForTheFrameToDisappear() {
        // Gỡ khung ngay sau lần đọc màu đầu tiên, nên lần đọc màu sau không còn phần tử.
        frame("const read = getComputedStyle; window.getComputedStyle = (e, p) => { if (e === frame) queueMicrotask(() => frame.remove()); return read(e, p) }") {
            assertTrue(it.showsRunning(), "khung đang hiện trước khi đọc")
            assertFalse(it.waitUntil(LIMIT) { it.runningFrame() == null }, "đọc dở nên hết giờ dù khung đã mất")
            assertAll({ assertFalse(it.showsRunning()) }, { assertNull(it.runningFrame()) })
        }
        frame("setTimeout(() => frame.remove(), 300)") {
            assertTrue(it.waitUntil(LIMIT) { !it.showsRunning() }, "khung mất sau 0,3 giây")
        }
        frame("") {
            assertFalse(it.waitUntil(READ_TIMEOUT) { !it.showsRunning() }, "đối chứng: khung còn thì không báo đã mất")
            assertEquals(listOf("WATCHING"), it.runningFrame()?.lines)
        }
    }

    private fun frame(script: String, check: (FaceVerificationPage) -> Unit) = withMarkup(
        "<main><div><div><h1>FaceID Access Control</h1></div></div><div class='rounded'><h2>VERIFICATION SETUP</h2>" +
            "<div class='bg-green-50'>WATCHING</div></div></main><script>const frame = document.querySelector('.bg-green-50'); $script</script>",
    ) { page ->
        page.setDefaultTimeout(READ_TIMEOUT.toDouble())
        check(FaceVerificationPage(page))
    }

    private companion object {
        const val READ_TIMEOUT = 500
        const val LIMIT = 5_000
    }
}
