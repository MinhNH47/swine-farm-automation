package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.spec.PpeSpec
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Tool
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Hộp Work zone, Uniform colours và việc trả lại cấu hình của camera. */
abstract class PpeConfigSupport : PpeLiveSupport() {
    protected val zone = ActiveZonePage(Tool.WORK_ZONE.label)
    protected val colours = UniformColoursPage()

    /** Tên riêng của lần chạy cho màu, bộ do test tạo. */
    protected val runName: String = "TC" + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now())

    // ── Đọc cấu hình ──────────────────────────────────────────────────────────

    protected fun savedZone(camera: Camera, step: Int): PpeSpec.WorkZone =
        PpeSpec.workZone(zoneResponse(camera, step), requireConfig("SF_TCPPE_ZONE_FIELDS"), requireConfig("SF_TCPPE_ZONE_SIZE"))
            ?: blocked(step, "chưa đọc được vùng PPE theo SF_TCPPE_ZONE_FIELDS, SF_TCPPE_ZONE_SIZE")

    protected fun savedSets(camera: Camera, step: Int): List<PpeSpec.UniformSet> =
        PpeSpec.rules(rulesResponse(camera, step), requireConfig("SF_TCPPE_RULE_FIELDS"))
            ?: blocked(step, "response rules khác SF_TCPPE_RULE_FIELDS")

    protected fun library(step: Int): List<PpeSpec.Colour> =
        PpeSpec.colours(assertOk(api { colours() }, step, "API thư viện màu"), requireConfig("SF_TCPPE_COLOUR_FIELDS"))
            ?: blocked(step, "response colors khác SF_TCPPE_COLOUR_FIELDS")

    private fun zoneResponse(camera: Camera, step: Int) = assertOk(api { zone(camera.code) }, step, "API vùng hoạt động")

    private fun rulesResponse(camera: Camera, step: Int) = assertOk(api { rules(camera.code) }, step, "API bộ đồng phục")

    // ── Trả lại ───────────────────────────────────────────────────────────────

    /**
     * Đăng ký trả vùng PPE của [camera] về ban đầu; gọi trước thao tác đầu tiên có thể ghi vùng.
     * Lúc trả chỉ thay phần PPE trên cấu hình mới nhất, để không ghi đè vùng đếm heo người khác vừa sửa.
     */
    protected fun keepZone(camera: Camera) {
        val original = zoneResponse(camera, 1)
        val paths = requireConfig("SF_TCPPE_ZONE_FIELDS")
        keep(SAVE_ZONE, "zone", "vùng của ${camera.code}", camera, { PpeSpec.restoredZone(zoneResponse(camera, 1), original, paths) }) { savedZone(camera, 1) }
    }

    protected fun keepSets(camera: Camera) {
        val original = PpeSpec.rawRules(rulesResponse(camera, 1))
        keep(SAVE_RULES, "rules", "bộ đồng phục của ${camera.code}", camera, { original }) { savedSets(camera, 1) }
    }

    /** Các bộ đang lưu với một tên khác, để request lưu của Operator có nội dung hợp lệ mà không xóa bộ nào. */
    protected fun renamedSets(camera: Camera, step: Int): String =
        PpeSpec.renamedRules(rulesResponse(camera, step), requireConfig("SF_TCPPE_RULE_FIELDS"), runName)
            ?: blocked(step, "${camera.code} cần có ít nhất 1 bộ đồng phục")

    /**
     * So theo dữ liệu đã đọc ở [read], trả lại bằng JSON của [body] vì API có thể kèm trường thời gian.
     * Request lưu [key] phải có ngay từ đầu, vì web lưu nhầm lúc bấm Close cũng cần trả lại được.
     */
    private fun keep(key: String, field: String, what: String, camera: Camera, body: () -> String?, read: () -> Any) {
        val call = ApiCall.parse(requireConfig(key)) ?: blocked(1, "$key sai dạng \"METHOD /api/path [body]\"")
        if (body() == null) blocked(1, "không đọc được $what trước test")
        val original = read()
        onTeardown(what) {
            if (read() != original) {
                val json = body()
                assertNotNull(json, "Trả lại: không ghép được $what từ cấu hình hiện tại")
                val saved = api { send(call.with(mapOf("cameraId" to camera.code, field to json))) }
                assertTrue(saved.isSuccess, "Trả lại: lưu $what trả ${saved.status}")
                assertEquals(original, read(), "Trả lại: $what khác ban đầu")
            }
        }
    }

    // ── Mở hộp ────────────────────────────────────────────────────────────────

    protected fun openZone(camera: Camera, step: Int) {
        ppe.open(Tool.WORK_ZONE)
        assertTrue(zone.waitUntil(OPEN_LIMIT) { zone.photo.loaded() && zone.title(camera.code) }, "Bước $step: hộp Work zone của ${camera.code} có khung hình")
    }

    protected fun closeZone(step: Int) {
        zone.click(ActiveZonePage.CLOSE)
        assertTrue(zone.waitUntil { !zone.photo.visibleDialog() }, "Bước $step: hộp Work zone đóng")
    }

    protected fun openColours(camera: Camera, step: Int) {
        ppe.open(Tool.COLOURS)
        assertTrue(colours.waitForOpen(OPEN_LIMIT) && colours.shows(camera.code), "Bước $step: hộp Uniform colours của ${camera.code} mở")
        assertTrue(colours.waitUntil(OPEN_LIMIT) { colours.colours().isNotEmpty() }, "Bước $step: thư viện có màu")
    }

    protected fun closeColours(step: Int) {
        colours.press(UniformColoursPage.CLOSE)
        assertTrue(colours.waitUntil { !colours.isOpen() }, "Bước $step: hộp Uniform colours đóng")
    }

    protected companion object {
        const val SAVE_ZONE = "SF_TCPPE_API_SAVE_ZONE"
        const val SAVE_RULES = "SF_TCPPE_API_SAVE_RULES"
        const val DELETE_COLOUR = "SF_TCPPE_EN_DELETE_COLOUR"
        const val START_REQUEST = "SF_TCPPE_API_START"
    }
}
