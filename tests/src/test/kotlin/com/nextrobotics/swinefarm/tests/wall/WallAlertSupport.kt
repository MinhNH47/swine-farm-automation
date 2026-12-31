package com.nextrobotics.swinefarm.tests.wall

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.camera.CameraFlowSupport
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.assertNotNull
import java.time.Instant

/** Phần chung của các ca có cảnh báo trên Camera Wall: tìm event theo camera và mã, xử lý đúng event của ca trên AI Events. */
abstract class WallAlertSupport : CameraFlowSupport() {
    protected lateinit var wall: CameraWallPage
    protected lateinit var eventTab: EventsPage
        private set

    protected data class Target(val id: String, val name: String, val zone: String)
    protected data class Evidence(val id: String, val event: JsonObject)
    protected data class EventWindow(val total: Int, val records: List<Evidence>) {
        val ids: Set<String> get() = records.map(Evidence::id).toSet()
    }

    /** Đăng nhập, dùng tab này cho Camera Wall và đọc danh sách camera đầy đủ. */
    protected fun openInventory(): List<ManagementCamera> {
        loginAs()
        wall = loginPage.onSameTab(::CameraWallPage)
        wall.setViewport(1440, 900)
        return CameraApiClient(tokenOf(), qaOrigin()).use { api ->
            val response = api.list()
            assertEquals(200, response.status, "Bước 1: GET /api/cameras")
            val cameras = CameraListSpec.completeManagementList(response)
            fixture(cameras != null, 1, "Cần danh sách camera đầy đủ để xác minh fixture riêng")
            assertNotNull(cameras, "Bước 1: danh sách camera đầy đủ")
            cameras
        }
    }

    protected fun requireWallPair(inventory: List<ManagementCamera>) {
        val online = config(1, "SF_TCWALL_ONLINE_CAMERA_ID")
        val offline = config(1, "SF_TCWALL_OFFLINE_CAMERA_ID")
        fixture(online != offline && inventory.all { it.reportedEdge != null } &&
            inventory.any { it.identity == online && it.reportedStatus.equals(ONLINE, true) } &&
            inventory.any { it.identity == offline && it.reportedStatus.equals(OFFLINE, true) }, 1,
            "Cần đúng hai camera Online/Offline và mọi camera đã gán Edge")
    }

    /** Số ở box có nhãn [label]; null khi chưa có box hoặc số chưa tải. */
    protected fun box(label: String): Int? = wall.metrics().singleOrNull { it.label == label }?.number

    /** Ô của [target] có nhãn Alert và viền đỏ khi [active], không có cả hai khi không. */
    protected fun alertIs(target: Target, active: Boolean): Boolean =
        wall.alertMatches(target.name, target.zone, active)

    // ── Event ─────────────────────────────────────────────────────────────────

    protected fun eventWindow(target: Target, step: Int, type: String? = null): EventWindow {
        var snapshot: EventWindow? = null
        assertTrue(wall.waitUntil { readEventWindow(target, step, type).also { snapshot = it } != null },
            "Bước $step: cần một lượt đọc event đủ và ổn định")
        return requireNotNull(snapshot)
    }

    private fun readEventWindow(target: Target, step: Int, type: String?): EventWindow? =
        EventApiClient(tokenOf(), qaOrigin()).use { api ->
            val records = mutableListOf<Evidence>()
            var expectedTotal: Int? = null
            do {
                val params = mutableMapOf<String, Any>("camera" to target.id, "limit" to PAGE_SIZE)
                if (records.isNotEmpty()) params["offset"] = records.size
                if (type != null) params["eventType"] = type
                val result = api.list(params)
                assertEquals(200, result.status, "Bước $step: GET /api/events")
                val page = EventResponseSpec.list(result)
                assertNotNull(page, "Bước $step: API events có items, total, offset và limit")
                if (expectedTotal == null) expectedTotal = page.total
                if (expectedTotal != page.total) return@use null
                assertEquals(records.size, page.offset, "Bước $step: offset kết quả")
                assertTrue(page.items.isNotEmpty() || page.total == records.size, "Bước $step: trang event còn dữ liệu")
                records += evidence(page.items, target, type, step)
            } while (records.size < expectedTotal)
            assertEquals(expectedTotal, records.size, "Bước $step: đọc đủ danh sách event")
            if (records.size != records.map(Evidence::id).toSet().size) return@use null
            EventWindow(records.size, records)
        }

    protected fun evidence(items: List<JsonObject>, target: Target, type: String?, step: Int): List<Evidence> = items.map {
        val id = EventResponseSpec.id(it)
        assertNotNull(id, "Bước $step: event có ID")
        assertEquals(target.id, EventResponseSpec.camera(it), "Bước $step: chỉ đọc event đúng camera fixture")
        if (type != null) assertEquals(type, EventResponseSpec.type(it), "Bước $step: đúng loại event")
        Evidence(id, it)
    }

    /** Mở AI Events ở tab riêng; lần sau chuyển lại tab đó, không tải lại. */
    protected fun openEventTab(step: Int) {
        if (!::eventTab.isInitialized) {
            eventTab = EventsPage(openNewTab())
            eventTab.navigate(EventsPage.PATH)
            assertTrue(eventTab.waitUntil { eventTab.chooseAllTime() }, "Bước $step: mở danh sách sự kiện")
        } else switchToTab(1)
    }

    protected fun changeThroughUi(target: Target, owned: Evidence, type: String, severity: String, status: String, step: Int): Instant {
        assertEquals(NEW, statusOf(target, owned, type, severity, step), "Bước $step: event riêng còn New")
        openEventTab(step)
        assertTrue(eventTab.waitUntil { eventTab.hasEventId(owned.id) }, "Bước $step: danh sách có duy nhất event của lượt")
        val action = Instant.now()
        assertTrue(eventTab.changeStatusById(owned.id, status), "Bước $step: bấm nút của đúng event")
        switchToTab(0)
        return action
    }

    protected fun awaitStatus(target: Target, owned: Evidence, type: String, severity: String, status: String, step: Int) {
        assertTrue(wall.waitUntil(UPDATE_MS) { statusOf(target, owned, type, severity, step) == status },
            "Bước $step: event của lượt chuyển $status")
    }

    protected fun statusOf(target: Target, owned: Evidence, type: String, severity: String, step: Int): String? =
        EventApiClient(tokenOf(), qaOrigin()).use { api ->
            val response = api.byId(owned.id)
            assertEquals(200, response.status, "Bước $step: GET chi tiết event của lượt")
            val event = EventResponseSpec.event(response)
            assertNotNull(event, "Bước $step: chi tiết event hợp lệ")
            assertTrue(EventResponseSpec.id(event) == owned.id && EventResponseSpec.camera(event) == target.id &&
                EventResponseSpec.type(event) == type && EventResponseSpec.severity(event) == severity &&
                EventResponseSpec.title(event) == EventResponseSpec.title(owned.event) &&
                EventResponseSpec.time(event) == EventResponseSpec.time(owned.event),
                "Bước $step: xác nhận danh tính event trước khi thao tác")
            EventResponseSpec.status(event)
        }

    protected fun resolveOwned(target: Target, owned: Evidence, type: String, severity: String, step: Int = 10) {
        if (statusOf(target, owned, type, severity, step) == NEW) {
            EventApiClient(tokenOf(), qaOrigin()).use { api ->
                assertTrue(api.updateStatus(owned.id, EventsPage.RESOLVED).isSuccess, "Bước $step: dọn đúng event New của lượt")
            }
            assertTrue(wall.waitUntil { statusOf(target, owned, type, severity, step) == EventsPage.RESOLVED },
                "Bước $step: xác nhận event của lượt đã Resolved")
        }
    }

    protected fun config(step: Int, key: String): String =
        EnvConfig.optional(key) ?: abort("Blocked bước $step. Thiếu fixture $key.")

    protected fun fixture(ready: Boolean, step: Int, reason: String) {
        if (!ready) abort<Nothing>("Blocked bước $step. $reason")
    }

    protected companion object {
        const val CAMERA_OFFLINE = "Camera Offline"
        const val LIVE = "LIVE"
        const val CRITICAL = "Critical"
        const val NEW = "New"
        const val UPDATE_MS = 5_000L
        const val EVENT_EVIDENCE_MS = 10_000L
        private const val PAGE_SIZE = 50
    }
}
