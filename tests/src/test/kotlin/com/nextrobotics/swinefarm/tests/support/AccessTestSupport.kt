package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage.DownloadedFile
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessModulePage
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.Paint
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/** Phần chung của test các trang kiểm soát ra/vào: request, quyền Operator, chữ do dev cung cấp, tệp tải về, lệnh bật pipeline. */
abstract class AccessTestSupport : BlockerTest() {
    protected val dialog = ConfirmDialogPage()

    @TempDir
    protected lateinit var files: Path

    /** Tài khoản đang đăng nhập ở phiên chính. */
    protected var sessionRole = Role.SYSTEM_ADMIN

    /** Biến khai báo số giây khởi động pipeline tối đa của module. */
    protected abstract val startSecondsKey: String

    /** Biến khai báo thư mục tệp ready/confirmed của người thao tác tại hiện trường. */
    protected abstract val checkpointKey: String

    private var checkpoints: InstallationCheckpoints? = null

    /** Lúc mọi lệnh bật đã gửi phải có kết quả, theo System.nanoTime; null khi test chưa gửi lệnh bật. */
    private var startSettled: Long? = null

    /** Trang của module đang hiện đúng dòng [text]. */
    protected abstract fun shows(text: String): Boolean

    /** Đăng nhập, mở [view] từ sidebar trên desktop trong 10 giây. */
    protected fun openModule(view: AccessModulePage, path: String, title: String, role: Role, step: Int) {
        loginAs(role)
        sessionRole = role
        view.setViewport(1440, 900)
        val start = System.nanoTime()
        fun remainingMs() = (OPEN_LIMIT - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)).coerceAtLeast(1)
        navBar.clickMenu(title, settleMs = 1, timeoutMs = remainingMs())
        assertTrue(view.waitForPath(path, remainingMs()), "Bước $step: URL $path trong 10 giây")
        assertTrue(view.waitForTitle(title, remainingMs()), "Bước $step: tiêu đề trang trong 10 giây")
    }

    /** Chờ người thao tác xác nhận [label]; hết hạn thì Blocked. [requested] chạy ngay sau khi ghi tệp ready. */
    protected fun confirm(step: Int, label: String, details: List<String>, requested: () -> Unit = {}): Instant {
        val request = requestAction(label, details)
        requested()
        return checkpoints().await(request) ?: blocked(step, "hết hạn chờ dev xác nhận $label")
    }

    internal fun requestAction(label: String, details: List<String>): InstallationCheckpoints.Request =
        checkpoints().request(label, details).also { log.info("Chờ người thao tác: {}", it.label) }

    internal fun checkpoints(): InstallationCheckpoints =
        checkpoints ?: InstallationCheckpoints(Path.of(requireConfig(checkpointKey)), testId).also { checkpoints = it }

    // ── API ───────────────────────────────────────────────────────────────────

    protected fun assertOk(result: ApiResult, step: Int, what: String): ApiResult =
        result.also { assertEquals(200, it.status, "Bước $step: $what trả 200") }

    /** Kỳ vọng 403 và response không phải tệp. */
    protected fun assertForbidden(call: ApiCall, step: Int, what: String, role: Role = Role.OPERATOR) {
        val result = ConfiguredApiClient(tokenOf(role)).use { it.send(call) }
        assertEquals(403, result.status, "Bước $step: $what trả 403")
        assertTrue(result.body.isBlank() || result.json != null, "Bước $step: $what không trả nội dung tệp")
    }

    /** Request ghi dữ liệu phát sinh khi chạy [action] và trong 1 giây sau đó. */
    protected fun writesDuring(action: () -> Unit): List<String> {
        clearNetwork()
        action()
        fun writes() = startedRequests().filter { it.path.startsWith("/api/") && it.method != "GET" }.map { "${it.method} ${it.path}" }
        navBar.waitUntil(WRITE_WINDOW) { writes().isNotEmpty() }
        return writes()
    }

    /** Quyền Operator phải ở giá trị mặc định; test không tự đổi quyền nhóm. */
    protected fun requireDefaultOperator() {
        credentialsOf(Role.OPERATOR)
        val groups = PermissionGroupSpec.groups(UserApiClient(tokenOf()).use { it.permissionGroups() })
        val operator = groups?.firstOrNull { it.name == "Operator" }?.permissions ?: blocked(1, "không đọc được quyền nhóm Operator")
        if (OPERATOR_DEFAULTS.any { (index, value) -> operator[index] != value }) blocked(1, "quyền nhóm Operator khác mặc định")
    }

    // ── Chữ do dev cung cấp ───────────────────────────────────────────────────

    /** Mọi chữ trong biến [key] hiện trên trang. */
    protected fun assertDevShown(key: String, step: Int, what: String) =
        assertEquals(emptyList<String>(), devMissing(key, step, what), "Bước $step: $what còn thiếu trên trang")

    /** Chờ rồi trả các chữ của [key] chưa từng hiện; thông báo có thể tự tắt nên chỉ cần thấy một lần. */
    protected fun devMissing(key: String, step: Int, what: String): List<String> {
        val waiting = devTexts(key, step, what).orEmpty().toMutableList()
        navBar.waitUntil { waiting.removeAll(::shows); waiting.isEmpty() }
        return waiting
    }

    protected fun devTexts(key: String, step: Int, what: String): List<String>? {
        val texts = EnvConfig.optional(key)?.split('|')?.map(String::trim)
        if (texts == null) block("Bước $step cần dev xác nhận $key ($what)")
        return texts
    }

    protected fun assertPaint(expected: List<String>, actual: Paint?, what: String) {
        assertNotNull(actual, "$what: không thấy nhãn")
        assertAll(
            listOf("nền" to actual.background, "chữ" to actual.color, "viền" to actual.border).zip(expected)
                .map { (part, hex) -> Executable { assertColor(hex, part.second, "$what, ${part.first}") } },
        )
    }

    // ── Ngày, tệp tải về ──────────────────────────────────────────────────────

    protected fun displayDate(date: LocalDate): String = DATE.format(date)

    protected val today: LocalDate get() = LocalDate.now(TimeText.VN_ZONE)

    /** Ngày của API (yyyy-MM-dd, dd/MM/yyyy hoặc mốc thời gian) có phải ngày [expected] giờ Việt Nam. */
    protected fun isDate(text: String?, expected: LocalDate): Boolean = text != null &&
        (text == expected.toString() || text == displayDate(expected) || TimeText.parseInstant(text)?.atZone(TimeText.VN_ZONE)?.toLocalDate() == expected)

    protected fun assertNoDownload(step: Int, press: () -> List<DownloadedFile>) {
        val path = navBar.currentPath()
        clearNetwork()
        val downloads = press()
        val requests = startedRequests().filter { DOWNLOAD_REQUEST.containsMatchIn(it.path) }.map { it.path.substringBeforeLast('/') }
        assertAll(
            { assertEquals(0, downloads.size, "Bước $step: không có tệp tải về") },
            { assertEquals(emptyList<String>(), requests, "Bước $step: không gửi request tải (không in tên file)") },
        )
        assertEquals(path, navBar.currentPath(), "Bước $step: trang giữ nguyên")
    }

    protected fun isImage(bytes: ByteArray): Boolean = bytes.size > 4 &&
        ((bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) || (bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte()))

    // ── Lệnh bật pipeline ─────────────────────────────────────────────────────

    /** Mọi thao tác có thể bật pipeline phải đi qua đây để bước trả lại biết phải theo dõi tới khi nào. */
    protected fun <T> issueStart(action: () -> T): T {
        val limit = startLimit()
        try {
            return action()
        } finally {
            startSettled = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(limit)
        }
    }

    /** Mili giây còn phải theo dõi sau lệnh bật cuối, tối thiểu 1 vì 0 là chờ không giới hạn. */
    protected fun startRemaining(): Long =
        startSettled?.let { TimeUnit.NANOSECONDS.toMillis(it - System.nanoTime()) }?.coerceAtLeast(1) ?: 1

    /** Thời gian khởi động pipeline tối đa do dev cung cấp, tính bằng mili giây. */
    protected fun startLimit(): Long = requireConfig(startSecondsKey).toLongOrNull()?.times(1_000)
        ?: blocked(1, "$startSecondsKey cần là số giây")

    protected companion object {
        const val DOWNLOAD_LIMIT = 30_000L
        const val NO_DOWNLOAD_WINDOW = 3_000L
        const val BLUE = NavBarPage.ACTIVE_BG
        const val GRAY_TEXT = "#6A7282"
        const val WHITE = "#FFFFFF"
        const val DASH = "—"
        val FAR_DATE: LocalDate = LocalDate.of(2027, 12, 31)
        val GREEN_TAG = listOf("#DCFCE7", "#016630", "#B9F8CF")
        val RED_TAG = listOf("#FFE2E2", "#9F0712", "#FFC9C9")
        val GRAY_TAG = listOf("#F3F4F6", "#1E2939", "#E5E7EB")
        val ORANGE_TAG = listOf("#FFEDD4", "#9F2D00", "#FFD6A7")
        val DATE_TEXT = Regex("""\d{2}/\d{2}/\d{4}""")
        val CLOCK_TEXT = Regex("""\d{2}:\d{2}:\d{2}""")
        val UPDATED_TIME = Regex("""\d{2}/\d{2}/\d{4} \d{2}:\d{2}:\d{2}""")
        private const val WRITE_WINDOW = 1_000L
        private val DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        private val DOWNLOAD_REQUEST = Regex("export|download|evidence", RegexOption.IGNORE_CASE)

        /** Vị trí quyền trong `PermissionGroupSpec` → giá trị mặc định của Operator. */
        private val OPERATOR_DEFAULTS = mapOf(0 to "false", 1 to "false", 3 to "false", 4 to "true")
    }
}
