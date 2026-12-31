package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.spec.PpeSpec
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Entry
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Status
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.START
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.STOP
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.ZONE
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Tab
import com.nextrobotics.swinefarm.pages.ppe.PpeVideoPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import java.time.Duration
import java.time.Instant

/**
 * Bật, tắt pipeline PPE và đo lượt do dev phát video mẫu hoặc người thật đi qua.
 * Test ghi tệp `ready`, chờ tệp `confirmed` có mốc giờ người rời vùng; không gửi MQTT hay ghi API để giả lượt.
 */
abstract class PpeLiveSupport : PpeSupport() {
    protected val video = PpeVideoPage()

    /** Camera được phép bật, tắt. Pipeline chung batch thì Blocked vì sẽ dừng cả camera của người khác. */
    protected fun dedicatedCamera(key: String = "SF_TCPPE_CAMERA_ID"): Camera {
        if (!EnvConfig.boolean("SF_TCPPE_PIPELINE_DEDICATED", false)) {
            blocked(1, "cần camera PPE không chung batch với camera khác (SF_TCPPE_PIPELINE_DEDICATED=true)")
        }
        startLimit()
        return stoppedCamera(key)
    }

    /** Camera riêng và người thao tác sẵn sàng phát video; kiểm trước khi mở web. */
    protected fun sampledCamera(key: String = "SF_TCPPE_CAMERA_ID"): Camera {
        requireConfig(checkpointKey)
        return dedicatedCamera(key)
    }

    // ── Pipeline ──────────────────────────────────────────────────────────────

    protected fun openAndStart(camera: Camera) {
        open()
        select(camera, 1)
        start(camera, 1)
    }

    protected fun start(camera: Camera, step: Int, tabIndex: Int = 0) {
        assertEquals(listOf(camera.zone, camera.label), selection(), "Bước $step: đúng camera trước khi bật pipeline")
        keepStopped(camera, tabIndex)
        issueStart { ppe.pressButton(START) }
        assertTrue(ppe.waitUntil(startLimit()) { pipeline(camera.code, step) == PipelineState.RUNNING }, "Bước $step: API ghi pipeline đang chạy")
        assertRunning(camera, step)
    }

    /** Khung xanh, LIVE và đúng camera đang khóa, trong 10 giây. */
    protected fun assertRunning(camera: Camera, step: Int) {
        assertTrue(ppe.waitUntil(OPEN_LIMIT) { ppe.runningFrame() != null && video.isLive() }, "Bước $step: có khung xanh và nhãn LIVE")
        assertAll(
            { assertEquals(listOf(camera.zone, camera.label), selection(), "Bước $step: Zone và Camera đang theo dõi") },
            { assertFalse(ppe.canChoose(ZONE) || ppe.canChoose(CAMERA), "Bước $step: Zone và Camera bị khóa") },
        )
    }

    /** Chỉ bấm Stop khi trang đang chọn đúng [camera], để không dừng pipeline của người khác. */
    protected fun stop(camera: Camera, step: Int) {
        if (ppe.buttonState(STOP) == null) ppe.openTab(Tab.VERIFICATION)
        assertTrue(
            ppe.waitUntil(OPEN_LIMIT) { selection() == listOf(camera.zone, camera.label) && ppe.buttonState(STOP)?.enabled == true },
            "Bước $step: trang đang theo dõi ${camera.label}, Stop Pipeline bấm được",
        )
        ppe.pressButton(STOP)
        assertTrue(ppe.waitUntil(startLimit()) { pipeline(camera.code, step) == PipelineState.STOPPED }, "Bước $step: API ghi pipeline đã tắt")
        assertTrue(ppe.waitUntil { ppe.buttonState(START)?.enabled == true }, "Bước $step: Start Pipeline bấm được")
        val stop = ppe.buttonState(STOP)
        assertAll(
            { assertTrue(stop?.enabled == false && stop.dimmed, "Bước $step: Stop Pipeline mờ") },
            { assertNull(ppe.runningFrame(), "Bước $step: khung xanh ẩn") },
        )
    }

    protected fun keepStopped(camera: Camera, tabIndex: Int = 0) = stopOnTeardown(
        "pipeline PPE của ${camera.code} tắt",
        active = { VehicleGateSpec.pipelineState(api { state(camera.code) }) != PipelineState.STOPPED },
        reopen = {
            switchToTab(tabIndex)
            reopen(camera)
        },
        stopReady = { ppe.buttonState(STOP)?.enabled == true },
        pressStop = { ppe.pressButton(STOP) },
    )

    /** Kiểm đúng camera trước khi bấm tắt để không dừng pipeline khác đang hiện trên trang. */
    private fun reopen(camera: Camera) {
        reopenAsAdmin(ppe, PpePage.PATH, PpePage.TITLE)
        assertTrue(ppe.waitUntil(OPEN_LIMIT) { ppe.canChoose(ZONE) || selection().last() == camera.label }, "Trả lại: trang hiện ${camera.label}")
        if (selection().last() != camera.label) select(camera, 1)
        assertEquals(camera.label, selection().last(), "Trả lại: đúng camera của test")
    }

    // ── Lượt kiểm tra ─────────────────────────────────────────────────────────

    /** Tối đa 5 lượt mới nhất của camera theo API. */
    protected fun recent(camera: Camera, step: Int): List<Entry> {
        val rows = parse(assertOk(api { recent(camera.code) }, step, "API kết quả gần đây"), step)
        assertTrue(rows.size <= PpeVideoPage.RECENT_LIMIT && rows.all { it.camera == camera.code }, "Bước $step: tối đa 5 lượt, chỉ của ${camera.code}")
        return rows
    }

    protected fun shownRecent(): List<PpeVideoPage.Recent> =
        video.recent(listOf(COMPLIANT, NON_COMPLIANT, UNKNOWN))

    /** Khối "Recent PPE results" có đúng các lượt [entries], cùng thứ tự. */
    protected fun showsRecent(entries: List<Entry>): Boolean =
        shownRecent().map { it.clock to it.status } == entries.map { TimeText.vietnamLines(it.at).last() to statusText(it.status) }

    /**
     * Nhờ dev phát [scenario] rồi kiểm đúng [count] lượt mới vào đầu khối trong 5 giây tính từ mốc người rời vùng.
     * [count] = 0: không có lượt mới suốt lúc phát và 5 giây sau đó. Trả các lượt mới, mới nhất trước.
     * [alsoShown] là điều kiện khác phải đúng trong cùng 5 giây đó, ví dụ ở tab trình duyệt thứ hai.
     */
    protected fun pass(
        camera: Camera, step: Int, label: String, scenario: String, count: Int = 1, alsoShown: (List<Entry>) -> Boolean = { true },
    ): List<Entry> {
        val before = recent(camera, step)
        assertTrue(ppe.waitUntil(OPEN_LIMIT) { showsRecent(before) }, "Bước $step: khối khớp API trước khi phát")
        val document = ppe.documentIdentity()
        var latest = before
        var firstMatch: Instant? = null
        var unexpected = false
        fun observe(): Boolean {
            latest = recent(camera, step)
            val fresh = added(before, latest)
            val same = latest.map { it.id } == before.map { it.id } && showsRecent(before)
            if (count == 0) {
                unexpected = unexpected || !same
                return unexpected
            }
            if (fresh.size == count && showsRecent(latest) && alsoShown(fresh)) {
                if (firstMatch == null) firstMatch = Instant.now()
            }
            return firstMatch != null
        }
        val request = requestAction(label, listOf(camera.code, scenario, LEFT_ZONE))
        val at = checkpoints().await(request, observe = { observe() })
            ?: blocked(step, "hết hạn chờ dev xác nhận $label")
        val deadline = at.plusMillis(LIVE_LIMIT)
        val left = Duration.between(Instant.now(), deadline).toMillis()
        if (left > 0 && (count == 0 || firstMatch == null)) ppe.waitUntil(left, ::observe)
        observe()
        assertEquals(document, ppe.documentIdentity(), "Bước $step: trang không tải lại")
        if (count == 0) {
            assertFalse(unexpected, "Bước $step: không có lượt mới")
            return emptyList()
        }
        val fresh = added(before, latest)
        assertAll(
            { assertEquals(count, fresh.size, "Bước $step: số lượt mới") },
            { assertTrue(firstMatch?.isAfter(deadline) == false, "Bước $step: lượt mới hiện đủ trên trang trong 5 giây") },
        )
        return fresh
    }

    protected fun assertScored(entries: List<Entry>, step: Int, status: Status, missing: List<PpeSpec.Item>) = assertAll(
        { assertEquals(listOf(status), entries.map { it.status }, "Bước $step: trạng thái lượt") },
        { assertEquals(listOf(missing), entries.map { it.missing }, "Bước $step: missingItems") },
    )

    /** Nội dung lượt đủ bộ, theo chữ dev cung cấp và tên bộ [set]. */
    protected fun assertSetNamed(detail: String, set: String, step: Int) {
        val template = devTexts("SF_TCPPE_EN_COMPLIANT_DETAIL", step, "nội dung lượt đủ bộ")?.first() ?: return
        assertEquals(template.replace("{set}", set), detail, "Bước $step: nội dung lượt đủ bộ")
    }

    protected companion object {
        const val NO_BOOTS = "Công nhân thiếu ủng, áo và quần đúng bộ, đứng trong vùng rồi ra"
        const val FULL_SET = "Công nhân mặc đủ 1 bộ đồng phục đã cấu hình, đứng trong vùng rồi ra"
        const val MISSING = "Missing: "
        private const val LEFT_ZONE = "Ghi mốc giờ lúc người rời vùng hoặc hết đoạn video"
    }
}

/** Các lượt của [after] chưa có trong [before], so theo mã lượt vì khối chỉ giữ 5 dòng. */
internal fun added(before: List<Entry>, after: List<Entry>): List<Entry> = after.filter { row -> before.none { it.id == row.id } }
