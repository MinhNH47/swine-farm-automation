package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.DashboardApiClient
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Duration.ISOLATION
import com.nextrobotics.swinefarm.tests.vehicle.VehiclePassSupport
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

@Tag("TCDASH")
@Tag("manual")
class DashboardBiosecurityTest : VehiclePassSupport() {
    @Test
    @Tag("TCDASH_040") @Tag("EdgeCase")
    @DisplayName("TCDASH_040 Dashboard đếm ba lỗi xe trong 5 giây và tự về 0 sau nửa đêm")
    fun TCDASH_040() {
        val home = ZonedDateTime.now(VN)
        if (home.toLocalTime() < LocalTime.of(23, 30) || home.toLocalTime() >= LocalTime.of(23, 59))
            blocked(1, "Cần bắt đầu trong khoảng 23:30–23:59 theo giờ Việt Nam")
        if (!EnvConfig.boolean("SF_DASH_ISOLATED", false)) blocked(1, "Cần chạy riêng và cô lập nguồn vi phạm của xe")
        val label = requireConfig("SF_DASH_BIOSECURITY_EN")
        val field = requireConfig("SF_DASH_040_FIELD")
        val reasons = requireConfig("SF_DASH_040_EVENT_MARKERS").split('|').map(String::trim)
        if (reasons.size != 3 || reasons.distinct().size != 3 || reasons.any(String::isBlank))
            blocked(1, "Cần ba dấu hiệu riêng trong event: phun, cách ly, rửa")
        listOf("SF_MQTT_HOST", "SF_CAMERA_ID", "SF_FARM_ID").forEach { requireConfig(it) }
        val area = flowGate()
        val cars = listOf("A", "B", "C").map { suffix ->
            val row = requireVehicle("SF_DASH_040_PLATE_$suffix")
            if (row.status != "active") blocked(1, "Xe $suffix chưa Active")
            row.plate
        }
        if (cars.distinct().size != 3) blocked(1, "Cần ba biển số khác nhau")
        val code = home.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
        val extra = "72B-9${code.takeLast(4)}"
        if (VehicleWhitelistSpec.find(whitelist(1), extra) != null) blocked(1, "Biển dùng cho lượt 4 đã đăng ký")
        openModule()
        chooseZone(area)
        if (area.codes.any { !gate.isTicked(it) }) blocked(1, "Cần tick đủ bốn camera của khu vực")
        keepDisinfection(area, wholeMinutes(disinfectionSeconds(area, 1), 1))
        keepDuration(area, ISOLATION, wholeMinutes(isolationSeconds(area, 1), 1), isolationDefault())
        saveTimes(area, 1, 1, 2)
        val dashboard = DashboardPage(openNewTab())
        dashboard.navigate(DashboardPage.PATH)
        switchToTab(0)
        fun value() = dashboard.metrics(listOf(label)).single()?.replace(",", "")?.toIntOrNull()
        assertTrue(dashboard.waitUntil { value() != null }, "Bước 1: Box vi phạm an toàn sinh học tải được")
        val baseline = value()
        assertNotNull(baseline, "Bước 1: Box có số nguyên")
        assertTrue(baseline >= 0, "Bước 1: Số vi phạm không âm")
        val document = dashboard.documentIdentity()
        val today = home.toLocalDate()
        val beforeMidnight = today.atTime(23, 59).atZone(VN).toInstant()
        fun checkWindow(step: Int) {
            if (Instant.now() >= beforeMidnight) blocked(step, "Bước 1–7 phải xong trước 23:59")
        }
        val actions = listOf(
            "$WASHED. Phun 45 giây, dừng trước khu cách ly.",
            "$WASHED. Phun 65 giây, rời khu cách ly sau 90 giây.",
            "$NOT_WASHED. Dừng sau bước rửa.",
        )
        cars.forEachIndexed { i, plate ->
            val step = i + 2
            checkWindow(step)
            val target = baseline + i + 1
            assertEquals(target - 1, value(), "Bước $step: Box có đúng số của lượt trước")
            var seen: Instant? = null
            fun observe() {
                if (seen == null && value() == target) seen = Instant.now()
            }
            val turn = pass(area, plate, step, "dash-vehicle-$step", actions[i] +
                " Tệp confirmed ghi thời điểm event vi phạm phát sinh.", distinctTurn = true, observe = ::observe)
            fun matching() = eventsOf(turn, step).filter { it.toString().contains(reasons[i], ignoreCase = true) }
            assertTrue(dashboard.waitUntil(5_000) {
                observe()
                matching().isNotEmpty()
            }, "Bước $step: Có event vi phạm đúng loại và biển")
            val event = matching().singleOrNull()
            assertNotNull(event, "Bước $step: Có đúng một event vi phạm của lượt")
            val occurred = EventResponseSpec.time(event)
            assertNotNull(occurred, "Bước $step: Có thời điểm event")
            assertTrue(Duration.between(occurred, turn.done).abs() <= Duration.ofSeconds(1),
                "Bước $step: Giờ từ checkpoint khớp giờ backend")
            val eventDeadline = minOf(occurred.plusSeconds(5), turn.done.plusSeconds(5))
            val remaining = Duration.between(Instant.now(), eventDeadline).toMillis()
            if (seen == null && remaining > 0) dashboard.waitUntil(remaining) { observe(); seen != null }
            val shown = seen
            assertNotNull(shown, "Bước $step: Dashboard tăng đúng một")
            assertTrue(shown >= occurred && shown <= eventDeadline,
                "Bước $step: Dashboard tăng trong tối đa 5 giây kể từ event")
            assertEquals(target, value(), "Bước $step: Box tăng đúng một vi phạm")
        }
        checkWindow(5)
        val expected = baseline + 3
        val unknown = pass(area, extra, 5, "dash-unregistered", "Phát lượt xe chưa đăng ký, không phun.", distinctTurn = true)
        val rejected = entryOf(area, unknown, 5)
        assertApiDecision(rejected, "denied", 5)
        if (rejected.registered == null) blocked(5, "API chưa cho biết lượt bị từ chối vì chưa đăng ký")
        assertFalse(rejected.registered == true, "Bước 5: Xe không đăng ký bị từ chối")
        assertFalse(dashboard.waitUntil(10_000) { value() != expected }, "Bước 5: Xe chưa đăng ký không tăng box trong 10 giây")
        checkWindow(6)
        val ppe = TestDataFactory.eventPayload("TCDASH atsh $code", "High", eventType = "PPE")
        assertTrue(publishEvent(ppe), "Bước 6: Broker xác nhận publish PPE")
        assertFalse(dashboard.waitUntil(10_000) { value() != expected }, "Bước 6: PPE không tăng box trong 10 giây")
        checkWindow(7)
        val response = DashboardApiClient(tokenOf()).use { it.overview() }
        assertEquals(200, response.status, "Bước 7: GET /api/dashboard")
        assertEquals(expected.toBigDecimal(), DashboardSpec.number(response, field), "Bước 7: API khớp V+3")
        checkWindow(7)
        switchToTab(1)
        val midnight = today.plusDays(1).atStartOfDay(VN).toInstant()
        val checkpoint = midnight.plusSeconds(60)
        val wait = Duration.between(Instant.now(), checkpoint).toMillis()
        assertTrue(wait > 0, "Bước 8: Bắt đầu quan sát trước 00:01")
        var reset = false
        var changedAfterReset = false
        dashboard.waitUntil(wait + 1_000) {
            val sameDocument = dashboard.documentIdentity() == document
            val count = value()
            val now = Instant.now()
            if (now >= midnight && count == 0) reset = true
            if (reset && count != 0) changedAfterReset = true
            !sameDocument || changedAfterReset || now >= checkpoint
        }
        assertEquals(document, dashboard.documentIdentity(), "Bước 8: Dashboard cùng document qua nửa đêm")
        assertFalse(changedAfterReset, "Bước 8: Box giữ 0 sau khi đã về 0")
        assertTrue(Instant.now() >= checkpoint, "Bước 8: Quan sát đến 00:01 rồi mới F5")
        assertTrue(reset, "Bước 8: Ô tự về 0 sau nửa đêm")
        assertEquals(0, value(), "Bước 8: Vi phạm của ngày mới bằng 0 lúc 00:01")
        val reloadStarted = System.nanoTime()
        dashboard.reload()
        assertTrue(observeWithin(dashboard, reloadStarted, 10_000) { dashboard.documentIdentity() != document && value() == 0 },
            "Bước 9: F5, Dashboard tải xong trong 10 giây và vẫn bằng 0")
        finishWithBlockers()
    }

    private companion object {
        val VN: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    }
}
