package com.nextrobotics.swinefarm.tests.nav

import com.nextrobotics.swinefarm.api.client.EdgeSystemApiClient
import com.nextrobotics.swinefarm.api.spec.EdgeSystemSpec
import com.nextrobotics.swinefarm.api.spec.NavEventSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.format.DateTimeFormatter
import java.util.Locale

@Tag("Windows")
class NavigationConfirmationTest : NavScenarioTest() {
    @Test
    @Tag("TCNAV_012")
    @Tag("HappyCase")
    @UiLanguage("vi")
    @DisplayName("TCNAV_012 Hộp xác nhận khởi động lại dịch vụ AI phủ cả trang, bấm Huỷ thì dịch vụ giữ nguyên")
    fun TCNAV_012() {
        val service = requireConfig(AI_SERVICE)
        val container = requireConfig(AI_CONTAINER)
        val restart = EdgeServicesPage.RESTART
        val question = "$restart $service?"
        val dialog = ConfirmDialogPage()
        val edge = EdgeServicesPage()
        loginAs()
        navBar.clickMenu(EdgeServicesPage.MENU_VI)
        edge.openServices()
        assertTrue(edge.waitUntil(ROUTE_TIMEOUT_MS) { edge.hasRunningService(service) }, "Bước 1: dịch vụ được chỉ định đang chạy")
        assumeTrue(edge.rowData(service).identity.getOrNull(1)?.substringBefore(" · ") == container,
            "Blocked: $AI_SERVICE và $AI_CONTAINER phải thuộc cùng một dòng")
        val initial = listedService(readServices(1), container, 1)
        assumeTrue(initial.group == EdgeSystemSpec.ServiceGroup.AI, "Blocked: $AI_CONTAINER phải là container của dịch vụ AI")
        val row = edge.rowData(service)
        val uptime = row.uptime
        val labels = listOf(question, service, restart, CANCEL, IMPACT, MISMATCH, row.status) + row.identity + uptime + edge.groupLabels()
        assertEquals(2, uptime.size, "Bước 1: cột thời gian chạy có dòng thời điểm bắt đầu")
        val shownStart = uptime.last()

        clearNetwork()
        edge.openRestartConfirmation(service)
        try {
            assertTrue(dialog.waitForOpen(), "Bước 2: hộp xác nhận mở")
            assertAll(
                { assertTrue(dialog.isCentered(), "Bước 2: hộp ở giữa màn hình") },
                { assertTrue(dialog.coversPage(), "Bước 2: cả trang, kể cả sidebar và header, bị phủ tối") },
                { assertServiceUntouched(2, edge, service, shownStart) },
            )

            val content = dialog.content()
            assertAll(
                { assertTrue(question in content, "Bước 3: tiêu đề là câu hỏi khởi động lại đúng dịch vụ") },
                { assertTrue(content.any { isConsequence(it, container, labels) },
                    "Bước 3: có câu nêu hậu quả") },
                { assertTrue(edge.confirmationInputVisible() && content.any { container in it }, "Bước 3: có ô gõ tên container") },
                { assertTrue(content.any { CANCEL in it }, "Bước 3: nút hủy ghi $CANCEL") },
                { assertTrue(dialog.cancelHasBorder(), "Bước 3: nút $CANCEL có viền") },
                { assertTrue(leftOf(dialog.cancelBox(), dialog.actionBox(restart)), "Bước 3: $CANCEL nằm bên trái $restart") },
            )

            dialog.clickBackdrop()
            assertFalse(dialog.waitUntil(CLOSE_WATCH_MS) { !dialog.isOpen() }, "Bước 4: bấm vùng phủ tối không đóng hộp")
            assertAll(
                { assertEquals(content, dialog.content(), "Bước 4: nội dung hộp không đổi") },
                { assertServiceUntouched(4, edge, service, shownStart) },
            )
        } finally {
            if (dialog.isOpen()) dialog.cancel()
        }
        assertTrue(dialog.waitUntil(ROUTE_TIMEOUT_MS) { !dialog.isOpen() }, "Bước 5: $CANCEL đóng hộp")
        assertServiceUntouched(5, edge, service, shownStart)
        assertTrue(startedRequests().none { it.method == "POST" && it.path.startsWith(EdgeSystemApiClient.SERVICES) },
            "Bước 5: web không gửi lệnh nào tới dịch vụ")

        val response = readServices(6)
        val current = listedService(response, container, 6)
        val startedAt = TimeText.parseInstant(current.startedAt)
        assertNotNull(startedAt, "Bước 6: API có thời điểm bắt đầu của container")
        assertAll(
            { assertEquals(initial.startedAt, current.startedAt, "Bước 6: thời điểm bắt đầu trong API không đổi") },
            { assertEquals(shownStart, "từ ${START_TEXT.format(startedAt)}", "Bước 6: thời điểm bắt đầu trong API bằng S0") },
        )
        assertEquals(requireConfig(RUNNING_VALUE), EdgeSystemSpec.status(response, container, requireConfig(STATUS_FIELD)),
            "Bước 6: container đang chạy")
    }

    @Test
    @Tag("TCNAV_014")
    @Tag("HappyCase")
    @DisplayName("TCNAV_014 Đổi trạng thái hai event seed mà không mở hộp xác nhận")
    fun TCNAV_014() {
        val first = fixture("TCNAV doi tt 1")
        val second = fixture("TCNAV doi tt 2")
        val dialogs = ConfirmDialogPage()
        val detail = EventDetailPage()
        loginAs()
        publishFixtures(1, first, second)
        events.open()
        awaitFixture(2, first)
        awaitFixture(3, second)

        for ((index, expected) in listOf(first to EventsPage.RESOLVED, second to EventsPage.FALSE_POSITIVE).withIndex()) {
            val step = index + 2
            val (seed, status) = expected
            val before = events.status(seed.detectedObject)
            assertNotNull(before, "Bước $step: đọc trạng thái của event ngay trước thao tác")
            assertNotEquals(status, before, "Bước $step: trạng thái trước thao tác khác trạng thái đích")
            val appeared = dialogs.observeConfirmation {
                events.changeStatus(seed.detectedObject, status)
                assertTrue(events.waitUntil(STATUS_TIMEOUT_MS) { events.status(seed.detectedObject) == status },
                    "Bước $step: trạng thái dòng đổi sang $status trong giới hạn kiểm tra")
            }
            assertFalse(appeared, "Bước $step: không xuất hiện hộp xác nhận hay lớp phủ")
        }

        events.clickViewEvidence(first.detectedObject)
        assertNotNull(detail.waitForDetail(), "Bước 4: mở chi tiết event đã xử lý")
        assertTrue(detail.waitUntil(ROUTE_TIMEOUT_MS) { detail.details() != null }, "Bước 4: chi tiết event tải xong")
        assertAll(
            { assertEquals(EventsPage.RESOLVED, detail.details()?.status, "Bước 4: Status là Resolved") },
            { assertFalse(detail.resetToNewVisible(), "Bước 4: không có thao tác Reset to New") },
        )

        val response = readEventList(5)
        assertAll(
            { assertEquals(EventsPage.RESOLVED, NavEventSpec.find(response, first.detectedObject)?.status, "Bước 5: API giữ Resolved cho event 1") },
            { assertEquals(EventsPage.FALSE_POSITIVE, NavEventSpec.find(response, second.detectedObject)?.status, "Bước 5: API giữ False Positive cho event 2") },
        )
    }

    @Test
    @Tag("TCNAV_015")
    @Tag("EdgeCase")
    @UiLanguage("vi")
    @DisplayName("TCNAV_015 Xác nhận restart phân biệt hoa thường và có thể hủy")
    fun TCNAV_015() {
        val service = requireConfig(TEST_SERVICE)
        val container = requireConfig(TEST_CONTAINER)
        val uppercase = container.uppercase(Locale.ROOT)
        assumeTrue(uppercase != container && container.length > 1,
            "Blocked: dev cần tên container có chữ thường và ít nhất hai ký tự để kiểm phân biệt hoa thường")
        val restart = EdgeServicesPage.RESTART
        val question = "$restart $service?"
        val dialog = ConfirmDialogPage(question)
        val edge = EdgeServicesPage()
        loginAs()
        navBar.clickMenu(EdgeServicesPage.MENU_VI)
        edge.openServices()
        assertTrue(edge.waitUntil(ROUTE_TIMEOUT_MS) { edge.hasRunningService(service) }, "Bước 1: dịch vụ được chỉ định đang chạy")

        val groups = edge.groups()
        val labels = edge.groupLabels()
        val group = groups.indices.singleOrNull { index ->
            groups[index].any { row ->
                row.identity.firstOrNull() == service && row.identity.getOrNull(1)?.substringBefore(" · ") == container
            }
        }
        assertNotNull(group, "Bước 1: tên dịch vụ và container phải thuộc cùng một dòng")
        val category = labels.getOrNull(group)?.substringBefore(" · ")
        assumeTrue(category in IMPACT_GROUPS, "Blocked: cần dịch vụ Hạ tầng hoặc Ứng dụng có mục TÁC ĐỘNG")
        val initial = containerState(container, 1)
        edge.openRestartConfirmation(service)
        try {
            assertTrue(dialog.waitForOpen(), "Bước 2: hộp xác nhận mở")
            assertAll(
                { assertTrue(dialog.isCentered() && dialog.coversPage(), "Bước 2: hộp ở giữa, phủ tối trang") },
                { assertTrue(dialog.content().contains(question) && dialog.content().contains(IMPACT), "Bước 2: đúng tiêu đề và khung tác động") },
                { assertTrue(dialog.content().contains("Để xác nhận, gõ $container vào ô bên dưới"), "Bước 2: hướng dẫn yêu cầu đúng tên container") },
                { assertEquals("", dialog.inputValue(), "Bước 2: ô nhập rỗng") },
                { assertFalse(dialog.actionEnabled(restart), "Bước 2: nút restart bị vô hiệu") },
                { assertTrue(dialog.actionLooksDisabled(restart), "Bước 2: nút restart nhìn mờ") },
            )
            dialog.fillConfirmation(uppercase)
            assertMismatch(3, dialog)
            dialog.fillConfirmation(container.dropLast(1))
            assertMismatch(4, dialog)
            dialog.appendConfirmation(container.takeLast(1))
            assertAll(
                { assertTrue(dialog.actionEnabled(restart), "Bước 5: nút bật khi khớp toàn bộ tên") },
                { assertFalse(dialog.content().contains(MISMATCH), "Bước 5: dòng chưa khớp biến mất") },
            )
            clearNetwork()
            dialog.cancel()
            assertAll(
                { assertTrue(dialog.waitUntil(ROUTE_TIMEOUT_MS) { !dialog.isOpen() }, "Bước 6: Hủy đóng hộp") },
                { assertTrue(edge.hasRunningService(service), "Bước 6: dịch vụ vẫn Đang chạy") },
                { assertTrue(pageErrors().isEmpty() && consoleErrors().isEmpty(), "Bước 6: web không báo lỗi khi Hủy") },
            )

            edge.openRestartConfirmation(service)
            assertTrue(dialog.waitForOpen(), "Bước 7: hộp mở lại")
            assertAll(
                { assertEquals("", dialog.inputValue(), "Bước 7: ô nhập được xóa") },
                { assertFalse(dialog.actionEnabled(restart), "Bước 7: nút restart bị vô hiệu") },
                { assertTrue(dialog.actionLooksDisabled(restart), "Bước 7: nút restart nhìn mờ") },
            )
            dialog.fillConfirmation(container)
            assertTrue(dialog.actionEnabled(restart), "Bước 8: nút restart được bật")
            if (!dialog.tryCloseButton()) {
                log.info("Bước 9: hộp không có nút X, đóng bằng Hủy")
                dialog.cancel()
            }
            assertAll(
                { assertTrue(dialog.waitUntil(ROUTE_TIMEOUT_MS) { !dialog.isOpen() }, "Bước 9: hộp đóng") },
                { assertTrue(edge.hasRunningService(service), "Bước 9: dịch vụ vẫn Đang chạy") },
            )
            assertEquals(initial, containerState(container, 10), "Bước 10: trạng thái, StartedAt và RestartCount không đổi")
        } finally {
            if (dialog.isOpen()) dialog.cancel()
        }
    }

    private fun containerState(container: String, step: Int): EdgeSystemSpec.Runtime {
        val response = readServices(step)
        val state = EdgeSystemSpec.runtime(response, container, requireConfig("SF_EDGE_RESTART_COUNT_FIELD"),
            requireConfig(STATUS_FIELD))
        assertNotNull(state, "Bước $step: API có container, trạng thái, StartedAt và RestartCount")
        assertEquals(requireConfig(RUNNING_VALUE), state.status, "Bước $step: container đang chạy")
        return state
    }

    private fun readServices(step: Int): ApiResult {
        val response = EdgeSystemApiClient(browserToken()).use { it.services() }
        assertEquals(200, response.status, "Bước $step: danh sách container")
        return response
    }

    private fun listedService(response: ApiResult, container: String, step: Int): EdgeSystemSpec.Service {
        val service = EdgeSystemSpec.services(response)?.singleOrNull { it.id == container }
        assertNotNull(service, "Bước $step: API có container được chỉ định")
        return service
    }

    private fun assertServiceUntouched(step: Int, edge: EdgeServicesPage, service: String, start: String) = assertAll(
        { assertTrue(edge.hasRunningService(service), "Bước $step: dịch vụ vẫn Đang chạy") },
        { assertEquals(start, edge.rowData(service).uptime.last(), "Bước $step: thời điểm bắt đầu vẫn là S0") },
    )

    private fun assertMismatch(step: Int, dialog: ConfirmDialogPage) {
        assertAll(
            { assertFalse(dialog.actionEnabled(EdgeServicesPage.RESTART), "Bước $step: nút restart vẫn vô hiệu") },
            { assertTrue(dialog.actionLooksDisabled(EdgeServicesPage.RESTART), "Bước $step: nút restart vẫn nhìn mờ") },
            { assertTrue(dialog.content().contains(MISMATCH), "Bước $step: có dòng chưa khớp") },
        )
    }

    companion object {
        /** Câu nêu hậu quả: đủ dài để là một câu, không phải câu hướng dẫn gõ tên container và không phải một trong [labels] (tiêu đề, nút, trạng thái, tên nhóm). */
        internal fun isConsequence(line: String, container: String, labels: List<String>): Boolean {
            val text = line.trim().trimEnd(':')
            return text.split(' ').size >= SENTENCE_WORDS && labels.none { it.equals(text, ignoreCase = true) } &&
                container !in text && !text.startsWith(TYPE_PROMPT)
        }

        private const val AI_SERVICE = "SF_TCNAV_AI_SERVICE"
        private const val AI_CONTAINER = "SF_TCNAV_AI_CONTAINER"
        private const val TEST_SERVICE = "SF_TEST_EDGE_SERVICE_NAME"
        private const val TEST_CONTAINER = "SF_TEST_EDGE_CONTAINER_NAME"
        private const val STATUS_FIELD = "SF_EDGE_STATUS_FIELD"
        private const val RUNNING_VALUE = "SF_EDGE_RUNNING_VALUE"
        private const val CANCEL = "Huỷ"
        private const val TYPE_PROMPT = "Để xác nhận"
        private const val SENTENCE_WORDS = 5
        private const val CLOSE_WATCH_MS = 1_000L
        private val START_TEXT = DateTimeFormatter.ofPattern("dd-MM-uuuu HH:mm").withZone(TimeText.VN_ZONE)
        private const val STATUS_TIMEOUT_MS = 3_000L
        private val IMPACT_GROUPS = setOf("HẠ TẦNG", "ỨNG DỤNG")
        private const val IMPACT = "TÁC ĐỘNG"
        private const val MISMATCH = "Chưa khớp — nút Khởi động lại chỉ bật khi gõ đúng tên container."
    }
}
