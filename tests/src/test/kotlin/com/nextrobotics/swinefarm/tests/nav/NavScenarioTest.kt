package com.nextrobotics.swinefarm.tests.nav

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.assertNotNull
import java.util.concurrent.TimeUnit.NANOSECONDS

@Tag("TCNAV")
abstract class NavScenarioTest : AppTest() {
    override val captureSessionArtifacts = false
    protected val layout = LayoutPage()
    protected val events = EventsPage()

    protected fun fixture(
        prefix: String,
        severity: String = TestDataFactory.DEFAULT_SEVERITY,
        ts: String = TestDataFactory.nowVnIso(),
    ): EventPayload = TestDataFactory.eventPayload(
        detectedObject = "$prefix $runId",
        severity = severity,
        ts = ts,
        cameraId = requireConfig("SF_CAMERA_ID"),
    )

    protected fun publishFixtures(step: Int, vararg fixtures: EventPayload) {
        fixtures.forEach {
            assertTrue(publishEvent(it), "Bước $step: MQTT broker xác nhận payload của ca kiểm thử")
        }
    }

    protected fun seedFixture(fixture: EventPayload) {
        assumeTrue(publishEvent(fixture), "Blocked: MQTT chưa xác nhận event Seed theo pre-condition")
    }

    protected fun awaitFixture(step: Int, fixture: EventPayload) {
        assertTrue(events.waitUntil(15_000) { events.hasDetection(fixture.detectedObject) },
            "Bước $step: AI Events có dòng của event thuộc lượt chạy")
    }

    protected fun readEventList(step: Int, limit: Int = 50, token: String = browserToken()): ApiResult {
        val response = EventApiClient(token).use { it.list(limit) }
        assertEquals(200, response.status, "Bước $step: GET /api/events trả HTTP 200")
        return response
    }

    protected fun browserToken(): String {
        val token = loginPage.localStorageItem(TOKEN_KEY)?.takeIf(String::isNotBlank)
        assertNotNull(token, "Phiên System Admin có token")
        return token
    }

    protected fun requireVisibleRoute(step: Int, path: String, title: String, action: () -> Unit) {
        val start = System.nanoTime()
        action()
        val left = ROUTE_TIMEOUT_MS - NANOSECONDS.toMillis(System.nanoTime() - start)
        assertTrue(left > 0 && layout.waitUntil(left) { layout.currentPath() == path && layout.isHeadingVisible(title) },
            "Bước $step: trang mở đúng đường dẫn và tiêu đề trong tối đa 10 giây")
    }

    companion object {
        protected const val ROUTE_TIMEOUT_MS = 10_000L
        protected const val EVENTS_TITLE = "AI Event Inbox"
        protected const val EVENTS_TITLE_VI = "Hộp thư sự kiện AI"
        private const val TOKEN_KEY = "cpf_token"
    }
}
