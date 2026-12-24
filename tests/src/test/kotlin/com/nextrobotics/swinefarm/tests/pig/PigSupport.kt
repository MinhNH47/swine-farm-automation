package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.Entry
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.vietnam
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.BATCH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.DIRECTION
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.EXPECTED
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.INBOUND
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.PATH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.SECTION
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.TITLE
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.ZONE
import com.nextrobotics.swinefarm.tests.support.*
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.Tag
import org.opentest4j.TestAbortedException

/** Cleanup failure must not turn a failed test into an assumption abort. */
internal fun withRecovery(message: String, restore: () -> Unit, exercise: () -> Unit) {
    var original: Throwable? = null
    try {
        exercise()
    } catch (failure: Throwable) {
        original = failure
        throw failure
    } finally {
        try {
            restore()
        } catch (problem: Throwable) {
            val recovery = AssertionError(message, problem)
            if (original == null || original is TestAbortedException) {
                original?.let(recovery::addSuppressed)
                throw recovery
            }
            original.addSuppressed(recovery)
        }
    }
}

@Tag("TCPIG")
abstract class PigSupport : AppTest() {
    override val serverUrl: String?
        get() = EnvConfig.baseUrl.takeIf { it == EnvConfig.optional("SF_TCPIG_QA_ORIGIN") }

    override val captureSessionArtifacts = false
    override val captureVisualArtifacts = false
    protected val ui = PigCountingPage()
    protected val history = PigCountingHistoryPage()
    protected val stamp = ZonedDateTime.now(vietnam).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
    protected val batch = "TCP$stamp"
    protected val today = LocalDate.now(vietnam)

    protected fun blocked(step: Int, reason: String): Nothing = abort("Blocked: Bước $step: $reason")
    protected fun fixture(key: String, step: Int = 1) =
        EnvConfig.optional("SF_TCPIG_$key")?.takeIf(String::isNotBlank) ?: blocked(step, "Thiếu SF_TCPIG_$key")

    private val signals by lazy { InstallationCheckpoints(Path.of(fixture("CHECKPOINTS")), testId) }

    protected fun signal(name: String, step: Int, details: List<String> = emptyList()): Instant {
        val request = signals.request(name, details)
        log.info("Bước {}: Chờ xác nhận {}", step, request.label)
        return signals.await(request) ?: blocked(step, "Thiếu xác nhận $name")
    }

    protected fun emptySnapshot(step: Int, historyOnly: Boolean, verify: () -> Unit) {
        val original = sessions(step)
        if (original.isEmpty()) blocked(step, "Chưa có dữ liệu gốc để xác nhận hoàn nguyên")
        fun identities(rows: List<Entry>) = rows.associate { it.id to Triple(it.camera, it.batch, it.session.start) }
        val baseline = identities(original)
        fixture("CHECKPOINTS", step)
        withRecovery("Bước $step: Cần kiểm tra và trả bộ dữ liệu QA gốc", restore = {
            signal("restore-snapshot", step)
            ui.reload()
            ready()
            val restored = sessions(step)
            assertTrue(identities(restored) == baseline &&
                restored.filter { it.session.saved }.toSet() == original.filter { it.session.saved }.toSet(),
                "Bước $step: Danh sách phiên hoặc phiên đã lưu chưa khôi phục")
        }) {
            signal("empty-snapshot", step, listOf("Switch isolated QA dataset. Keep original sessions."))
            ui.reload()
            ready()
            if (LocalDate.now(vietnam) != today) blocked(step, "Qua ngày khi chuyển dữ liệu")
            val rows = sessions(step)
            val populated = if (historyOnly) rows.isNotEmpty() else PigHistorySpec.totals(rows, today).first() != 0L
            if (populated) blocked(step, "Dữ liệu QA chưa rỗng")
            verify()
        }
    }

    protected fun open(role: Role = Role.SYSTEM_ADMIN, mobile: Boolean = false) {
        if (fixture("QA_ORIGIN") != EnvConfig.baseUrl) blocked(1, "Sai origin QA")
        loginAs(role, waitForSidebar = !mobile)
        if (mobile) ui.navigate(PATH) else navBar.clickMenu(MENU)
        assertTrue(ui.waitForPath(PATH, 10_000), "Bước 1: Đường dẫn Pig Counting")
        ready()
    }

    protected fun ready() {
        assertTrue(ui.waitUntil { ui.visible(TITLE) && ui.visible(SECTION) }, "Bước 1: Tiêu đề và tab")
        assertTrue(ui.origin() == fixture("QA_ORIGIN"), "Bước 1: Origin ngoài QA")
    }

    protected fun openHistory() {
        history.openHistory()
        assertTrue(history.waitForTable(), "Bước 1: Bảng Counting History")
    }

    protected fun boxes(step: Int): List<Long> = ui.values().map { raw ->
        val value = raw.replace(",", "").toLongOrNull() ?: fail<Long>("Bước $step: Box không phải số")
        assertEquals(String.format(Locale.US, "%,d", value), raw, "Bước $step: Dấu nghìn")
        value
    }

    protected fun <T> pages(step: Int, fetch: (Int) -> ApiResult, parse: (ApiResult) -> List<T>?, key: (T) -> String?): List<T> {
        val rows = linkedMapOf<String, T>()
        var total: Int? = null
        do {
            val response = fetch(rows.size)
            assertEquals(200, response.status, "Bước $step: HTTP danh sách")
            val size = ResponseSpec.integerField(response.json, "total") ?: blocked(step, "Thiếu total")
            if (total != null && total != size) blocked(step, "Dữ liệu thay đổi giữa các trang")
            total = size
            if (ResponseSpec.integerField(response.json, "offset") != rows.size) blocked(step, "Chưa xác nhận offset")
            val items = parse(response) ?: blocked(step, "Chưa xác nhận đủ trường API")
            for (item in items) {
                val id = key(item) ?: blocked(step, "Thiếu ID")
                assertFalse(rows.containsKey(id), "Bước $step: ID trùng")
                rows[id] = item
            }
            if (rows.size > size || items.isEmpty() && rows.size < size) blocked(step, "Danh sách không đầy đủ")
        } while (rows.size < size)
        return rows.values.toList()
    }

    protected fun sessions(step: Int, role: Role = Role.SYSTEM_ADMIN): List<Entry> {
        val fields = fixture("FIELDS", step).split(",")
        if (fields.size != 4 || fields.distinct().size != 4 || fields.any(String::isBlank)) blocked(step, "Cần saved,expected,camera,batch")
        val schema = PigHistorySpec.Fields(fields[0], fields[1], fields[2], fields[3])
        return PigCountingApiClient(tokenOf(role)).use { api ->
            pages(step, api::sessions, { PigHistorySpec.entries(it, schema) }, Entry::id)
        }
    }

    protected fun cameras(step: Int) = PigCountingApiClient(tokenOf()).use { api ->
        pages(step, api::cameras, CameraListSpec::managementItems) { it.cameraId }.also { list ->
            if (list.any { it.name == null || it.zone == null || it.reportedStatus == null }) blocked(step, "Thiếu dữ liệu camera")
        }.filter { it.reportedStatus.equals("online", true) }
    }

    protected fun select(camera: String = fixture("CAMERA"), step: Int = 1) {
        val c = cameras(step).singleOrNull { it.cameraId == camera } ?: blocked(step, "Cần camera Online gán dịch vụ")
        val name = "${c.name} ($camera)"
        ui.choose(ZONE, requireNotNull(c.zone))
        ui.choose(CAMERA, name)
        assertEquals(name, ui.selected(CAMERA), "Bước $step: Chọn camera")
    }

    protected fun prepare(code: String = batch, expected: String = "50") {
        ui.fill(BATCH, code)
        ui.fill(EXPECTED, expected)
        ui.choose(DIRECTION, INBOUND)
        assertEquals(listOf(code, expected, INBOUND), listOf(ui.value(BATCH), ui.value(EXPECTED), ui.selected(DIRECTION)),
            "Bước 1: Dữ liệu phiên")
    }

    protected fun checkReset(selection: List<String>, step: Int) {
        assertTrue(ui.waitUntil { ui.value(BATCH).isEmpty() && ui.value(EXPECTED).isEmpty() }, "Bước $step: Xóa hai ô")
        assertFalse(ui.dialogOpen(), "Bước $step: Hộp còn mở")
        assertEquals(selection, selection(), "Bước $step: Giữ khu vực, camera và chiều")
    }

    protected fun selection() = listOf(ZONE, CAMERA, DIRECTION).map(ui::selected)

    protected fun evidence(index: Int, entry: Entry, step: Int, digest: String? = null) {
        history.openEvidence(index)
        assertTrue(ui.waitUntil { ui.dialogOpen() && ui.dialogFits() }, "Bước $step: Hộp trong màn hình")
        val path = "counting/${entry.camera}/${entry.id}.mp4"
        val start = entry.session.start.atZoneSameInstant(vietnam).format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        assertTrue(history.evidenceText().contains(path) && history.evidenceText().contains("${entry.camera} · $start"),
            "Bước $step: Đường dẫn, camera và giờ")
        assertEquals(entry.id, history.videoHeading(), "Bước $step: Tiêu đề phiên")
        assertTrue(history.videoControls(), "Bước $step: Icon tải và đóng")
        assertColor("#111827", history.videoBackground(), "Bước $step: Nền video")
        history.play()
        val old = history.playback().toDouble()
        assertTrue(ui.waitUntil { history.playback().toDouble() > old }, "Bước $step: Video không tiến")
        val sourceMatches = history.sourceMatches(path)
        val seconds = java.time.Duration.between(entry.session.start, entry.session.stop).toMillis() / 1000.0
        assertEquals(seconds, history.duration().toDouble(), 1.0, "Bước $step: Thời lượng")
        val downloads = history.downloadVideo(fixture("DOWNLOAD", step))
        assertEquals(1, downloads.size, "Bước $step: Tải một video")
        val bytes = downloads.single().bytes
        assertTrue(bytes.size > 12 && String(bytes, 4, 4) == "ftyp", "Bước $step: Tệp MP4")
        ui.press(fixture("CLOSE", step))
        assertTrue(ui.waitUntil { !ui.dialogOpen() }, "Bước $step: Đóng video")
        if (digest != null) {
            val actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))
            assertTrue(actual.equals(digest, true), "Bước 5: File không khớp bản MP4 đối chứng")
            if (sourceMatches == null) blocked(4, "Chờ ánh xạ nguồn phát blob với phiên")
            assertTrue(sourceMatches == true, "Bước 4: Nguồn phát không khớp đường dẫn phiên")
        }
    }

    companion object {
        const val MENU = "Pig Counting"
        val COLUMNS = listOf("SESSION ID", "BATCH ID", "CAMERA", "DIRECTION", "START TIME", "STOP TIME",
            "EXPECTED", "AI COUNT", "DIFF", "COUNT STATUS", "EVIDENCE")
    }
}
