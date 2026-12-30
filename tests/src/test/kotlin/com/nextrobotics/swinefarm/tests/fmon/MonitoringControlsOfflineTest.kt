package com.nextrobotics.swinefarm.tests.fmon

import com.microsoft.playwright.Page
import com.microsoft.playwright.Route
import com.nextrobotics.swinefarm.api.client.MonitoringClient
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.SavedZone
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.net.URI

/** Tắt pipeline, vẽ, lưu và trả lại vùng trên trang tự viết: vùng đang lưu là biến `stored` trong trang, không mở web, không gọi API. */
class MonitoringControlsOfflineTest {

    @Test
    @DisplayName("Khung xanh mất đúng lúc đang được đọc: vẫn thấy pipeline đã tắt")
    fun stopsWhenTheFrameVanishesWhileBeingRead() = farm(LEFT) { farm ->
        farm.page.setDefaultTimeout(1_000.0)
        assertTrue(farm.view.isWatching())
        farm.controls.stop("Bước 7", 5_000)
        assertFalse(farm.view.isWatching())
    }

    @Test
    @DisplayName("Vùng đang lưu tới hộp sau ảnh: chờ xong mới vẽ, cả khi camera chưa có vùng")
    fun drawsOnlyAfterTheStoredZoneArrived() {
        for (stored in listOf(TRIANGLE, emptyList())) farm(stored) { farm ->
            farm.controls.openZone("Bước 5")
            assertEquals(stored.size, farm.zone.count(), "số đỉnh khi hộp vừa mở xong")
            assertNull(farm.controls.draw(LEFT))
            farm.controls.save("Bước 5")
            assertTrue(farm.saved(LEFT), "vùng đã lưu ${farm.stored()}")
        }
    }

    @Test
    @DisplayName("Vùng ban đầu phủ toàn khung hình, đỉnh ở đúng mép ảnh: vẽ lại được")
    fun redrawsCornersAtTheImageEdge() = farm(LEFT) { farm ->
        farm.controls.openZone("Bước 7")
        assertNull(farm.controls.draw(WHOLE))
        farm.controls.save("Bước 7")
        assertTrue(farm.saved(WHOLE), "vùng đã lưu ${farm.stored()}")
    }

    @Test
    @DisplayName("Vùng có 2 đỉnh sát nhau không vẽ lại được: nêu lý do, chưa lưu gì")
    fun refusesAZoneThatCannotBeRedrawn() = farm(CROWDED) { farm ->
        farm.controls.openZone("Bước 1")
        val corners = requireNotNull(farm.controls.corners())
        assertAll(
            { assertNotNull(farm.controls.draw(corners)) },
            { assertTrue(farm.saved(CROWDED)) },
        )
    }

    @Test
    @DisplayName("Trả vùng gốc: chờ lần lưu cuối của ca có kết quả, vẽ lại, đọc lại đúng vùng gốc")
    fun restoresTheOriginalZone() = farm(WHOLE) { farm ->
        farm.page.evaluate("zone => setTimeout(() => { stored = zone }, 700)", LEFT.map { listOf(it.x, it.y) })
        assertNull(farm.restore(WHOLE, last = LEFT))
        assertAll(
            { assertTrue(farm.saved(WHOLE), "vùng đã lưu ${farm.stored()}") },
            { assertEquals(1, farm.saves(), "số lần lưu") },
        )
    }

    @Test
    @DisplayName("Đã về vùng gốc thì không vẽ lại; không đọc được vùng đang lưu thì không ghi đè")
    fun leavesTheZoneAloneWhenNothingCanBeSaid() = farm(WHOLE) { farm ->
        assertAll(
            { assertNull(farm.restore(WHOLE, last = WHOLE)) },
            { assertNotNull(farm.restore(WHOLE, last = LEFT, limitMs = 300) { null }) },
            { assertEquals(0, farm.saves(), "số lần lưu") },
        )
    }

    private class Farm(val page: Page) {
        val view = MonitoringPage(page)
        val zone = ActiveZonePage(tab = page)
        val controls = MonitoringControls(view, zone, CAMERA)

        fun stored(): SavedZone = SavedZone((page.evaluate("() => stored") as List<*>).map { corner -> (corner as List<*>).map { (it as Number).toDouble() } }, null, null)
        fun saved(corners: List<Point>) = savedZone(corners).matches(stored())
        fun saves() = (page.evaluate("() => saves") as Number).toInt()

        fun restore(original: List<Point>, last: List<Point>, limitMs: Long? = null, read: () -> SavedZone? = ::stored): String? =
            restoreZone(savedZone(original), savedZone(last)::matches, read, { limit, reached -> view.waitUntil(limitMs ?: limit, reached) }) {
                controls.openZone("Trả lại")
                assertNull(controls.draw(original))
                controls.save("Trả lại")
            }
    }

    /** Response đọc vùng tới sau khi ảnh đã hiện 900 ms: trang gửi thêm request `/api/late` để test biết lúc nào trả. */
    private fun farm(stored: List<Point>, check: (Farm) -> Unit) = withMarkup("") { page ->
        val held = mutableListOf<Route>()
        page.route("**/*") { route ->
            when (URI(route.request().url()).path) {
                "/" -> route.fulfill(Route.FulfillOptions().setContentType("text/html").setBody(page(stored)))
                MonitoringClient.zonePath(CAMERA) -> held += route
                else -> {
                    held.forEach { it.fulfill(Route.FulfillOptions().setBody("{}")) }
                    held.clear()
                    route.fulfill(Route.FulfillOptions().setBody("{}"))
                }
            }
        }
        page.navigate(URI("https", "farm.test", "/", null).toString())
        check(Farm(page))
    }

    /** Hộp có ảnh ngay khi mở. Khung xanh mất 300 ms sau khi bấm Stop, hoặc sớm hơn nếu có ai đọc màu của nó. */
    private fun page(stored: List<Point>) = """<!DOCTYPE html><main><div><div><h1>Face Monitoring</h1></div></div>
        <div class="rounded"><h2>${MonitoringPage.SETUP}</h2><button id="drawButton">${MonitoringPage.DRAW}</button>
            <div id="running" class="border rounded"><p>${MonitoringPage.WATCHING}</p><p>$CAMERA</p></div>
            <button id="startButton" disabled>${MonitoringPage.START}</button><button id="stopButton">${MonitoringPage.STOP}</button></div></main>
        <div role="dialog" id="box" hidden><h2>Active zone</h2><p>$CAMERA</p><svg class="lucide lucide-x" width="16" height="16"></svg>
            <div style="position:relative;width:400px;height:200px"><img src="$PIXEL" style="display:block;width:400px;height:200px">
                <svg id="overlay" style="position:absolute;left:0;top:0;width:400px;height:200px"></svg></div>
            <button id="clearButton">${ActiveZonePage.CLEAR}</button><button id="saveButton">${ActiveZonePage.SAVE}</button></div>
        <script>
            let stored = ${stored.map { listOf(it.x, it.y) }}, shape = [], saves = 0
            const render = () => {
                const dots = shape.map(([x, y]) => [x * 400, y * 200])
                overlay.innerHTML = '<polygon points="' + dots.join(' ') + '"></polygon>' + dots.map(([x, y]) => '<circle cx="' + x + '" cy="' + y + '" r="5"></circle>').join('')
            }
            overlay.onclick = e => {
                if (e.target.tagName === 'circle') return
                const frame = overlay.getBoundingClientRect()
                shape.push([(e.clientX - frame.x) / frame.width, (e.clientY - frame.y) / frame.height])
                render()
            }
            drawButton.onclick = async () => {
                box.hidden = false
                shape = []
                render()
                setTimeout(() => fetch('/api/late'), 900)
                await fetch('${MonitoringClient.zonePath(CAMERA)}')
                shape = stored.map(corner => [...corner])
                render()
            }
            clearButton.onclick = () => { shape = []; render() }
            saveButton.onclick = () => { stored = shape; saves++; box.hidden = true }
            const styleOf = window.getComputedStyle.bind(window)
            const watching = document.getElementById('running')
            const gone = () => { watching.remove(); startButton.disabled = false; stopButton.disabled = true }
            stopButton.onclick = () => {
                setTimeout(gone, 300)
                window.getComputedStyle = element => { const style = styleOf(element); if (watching.contains(element)) gone(); return style }
            }
        </script>"""

    private companion object {
        const val CAMERA = "CAM-1"
        const val PIXEL = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
        val LEFT = listOf(Point(.05, .1), Point(.45, .1), Point(.45, .9), Point(.05, .9))
        val TRIANGLE = listOf(Point(.2, .2), Point(.8, .2), Point(.5, .8))
        val WHOLE = listOf(Point(.0, .0), Point(1.0, .0), Point(1.0, 1.0), Point(.0, 1.0))
        val CROWDED = listOf(Point(.2, .2), Point(.205, .2), Point(.8, .8), Point(.2, .8))

        fun savedZone(corners: List<Point>) = SavedZone(corners.map { listOf(it.x, it.y) }, null, null)
    }
}
