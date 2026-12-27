package com.nextrobotics.swinefarm.tests.edge

import com.microsoft.playwright.TimeoutError
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

/** Kiểm phần phối hợp với người thao tác trên máy Edge, không mở web. */
class EdgeOperatorTest {
    @TempDir
    lateinit var root: Path

    @Test
    @DisplayName("Giờ thao tác ghi muộn không làm kết quả quá hạn thành đạt")
    fun lateNoteNeverPasses() {
        val changed = START
        val shown = START.plusSeconds(8)
        fun timing(written: Instant, changed: Instant?, shown: Instant?) = OperatorNote(written) { changed }.timing(shown, LIMIT)
        assertAll(
            { assertEquals(Timing.IN_TIME, timing(START, changed, shown), "ghi đúng giờ, web đổi sau 8 giây") },
            { assertEquals(Timing.IN_TIME, timing(START, null, shown), "API chưa thấy đổi thì theo giờ ghi") },
            { assertEquals(Timing.UNMEASURED, timing(START.plusSeconds(5), changed, shown), "ghi muộn 5 giây, trong hạn thì chưa kết luận") },
            { assertEquals(Timing.TOO_LATE, timing(START.plusSeconds(5), changed, START.plusSeconds(12)), "tính từ giờ ghi chỉ 7 giây nhưng thực tế 12 giây") },
            { assertEquals(Timing.TOO_LATE, timing(START, changed, START.plusSeconds(11)), "quá hạn") },
            { assertEquals(Timing.TOO_LATE, timing(START, changed, null), "web không đổi") },
        )
    }

    @Test
    @DisplayName("Lượt đọc API hỏng không bị tính là trạng thái đã đổi")
    fun unreadableStateIsNoChange() {
        val broken = StateWatch("running") { null }
        val same = StateWatch("running") { "running" }
        val changed = StateWatch("running") { "exited" }
        listOf(broken, same, changed).forEach(StateWatch::check)
        assertAll(
            { assertNull(broken.changedAt, "đọc không được") },
            { assertNull(same.changedAt, "không đổi") },
            { assertNotNull(changed.changedAt, "đã đổi") },
        )
    }

    @Test
    @DisplayName("Thay đổi trên web thấy được trước khi người thao tác ghi tệp xác nhận")
    fun changeIsSeenBeforeConfirmation() {
        val shown = FirstSeen { true }
        val written = operator().ask("PPE_STOPPED", emptyList()) {
            shown.check()
            confirm("PPE_STOPPED")
        }
        assertNotNull(written, "tệp xác nhận dùng được")
        val seen = shown.at
        assertNotNull(seen, "dấu hiệu được ghi trong lúc chờ")
        assertTrue(seen <= written, "thấy trước giờ ghi trong tệp")
    }

    @Test
    @DisplayName("Web không hiện dòng cần đọc thì vẫn chờ tiếp và nhận được tệp xác nhận")
    fun missingElementKeepsWaiting() {
        var reads = 0
        val written = operator().ask("PPE_STOPPED", emptyList()) {
            if (++reads == 3) confirm("PPE_STOPPED")
            throw TimeoutError("dòng PPE không có trên bảng")
        }
        assertNotNull(written, "tệp xác nhận dùng được dù mọi lượt đọc web đều hết giờ")
        assertEquals(3, reads, "mỗi lượt hết giờ không kết thúc cả thời gian chờ")
    }

    @Test
    @DisplayName("Vòng chờ dừng do mất kết nối thì yêu cầu đang treo vẫn được báo hủy")
    fun brokenWaitLeavesTheRequestPending() {
        val operator = operator()
        assertThrows(IllegalStateException::class.java) { operator.ask("OVERVIEW_500", emptyList()) { error("mất kết nối") } }
        assertTrue(operator.unanswered, "yêu cầu còn treo")
        assertTrue(operator.restore(RESTORED, GUIDE, { false }) { true }, "máy chưa bị đổi")
        assertTrue(ready(RESTORED), "có tệp báo hủy")
    }

    @Test
    @DisplayName("API còn báo lần chạy cũ thì vẫn nhờ bật lại PPE")
    fun staleApiStillAsksForRestore() {
        val stale = ServiceKeeper("running") { PpeState("cũ", "running") }
        assertTrue(operator().restore(RESTORED, GUIDE, { !stale.restored() }, stale::restored), "chưa đổi thì không nhờ")
        stale.changed(PpeState("cũ", "running"))
        val operator = operator { confirm(RESTORED) }
        assertFalse(operator.restore(RESTORED, GUIDE, { !stale.restored() }, stale::restored), "API chưa thấy lần chạy mới thì chưa tính là đã trả")
        assertTrue(ready(RESTORED), "có tệp nhờ trả lại")
    }

    @Test
    @DisplayName("Máy đang ở trạng thái đầu và mọi yêu cầu đã trả lời thì không nhờ thêm")
    fun cleanMachineNeedsNoRestore() {
        assertTrue(operator().restore(RESTORED, GUIDE, { false }) { true })
        assertFalse(ready(RESTORED), "không có tệp nhờ trả lại")
    }

    @Test
    @DisplayName("Máy bị đổi thì có tệp nhờ trả lại, chưa ai làm thì báo chưa trả lại")
    fun changedMachineAlwaysAsksForRestore() {
        assertFalse(operator().restore(RESTORED, GUIDE, { true }) { true }, "chưa có xác nhận thì chưa tính là đã trả")
        assertTrue(ready(RESTORED), "có tệp nhờ trả lại")
    }

    @Test
    @DisplayName("Người thao tác xác nhận nhưng máy chưa về trạng thái đầu thì vẫn báo chưa trả lại")
    fun confirmationAloneIsNotRestored() {
        val operator = operator { confirm(RESTORED) }
        assertFalse(operator.restore(RESTORED, GUIDE, { true }) { false })
    }

    @Test
    @DisplayName("Không đọc được trạng thái lúc kết thúc thì vẫn nhờ trả lại")
    fun unknownStateAsksForRestore() {
        assertFalse(operator().restore(RESTORED, GUIDE, { error("trang đã đóng") }) { true })
        assertTrue(ready(RESTORED), "có tệp nhờ trả lại")
    }

    @Test
    @DisplayName("Yêu cầu hết giờ chờ được báo hủy để người thao tác không làm sau khi TC dừng")
    fun unansweredRequestIsCancelled() {
        val operator = operator()
        assertNull(operator.ask("PPE_STOPPED", emptyList()))
        assertTrue(operator.unanswered, "ghi nhận yêu cầu chưa trả lời")
        assertTrue(operator.restore(RESTORED, GUIDE, { false }) { true }, "máy chưa bị đổi")
        assertTrue(ready(RESTORED), "có tệp báo hủy")
    }

    @Test
    @DisplayName("Mã thoát không lẫn với giờ dừng hay số dài hơn")
    fun exitCodeStandsAlone() {
        assertAll(
            { assertTrue(exitCodePattern("137").containsMatchIn("Stopped 14:05 · exit code 137")) },
            { assertTrue(exitCodePattern("0").containsMatchIn("Exited (0)")) },
            { assertFalse(exitCodePattern("0").containsMatchIn("Stopped 10:00")) },
            { assertFalse(exitCodePattern("14").containsMatchIn("Stopped 14:05 · exit code 137")) },
            { assertFalse(exitCodePattern("13").containsMatchIn("exit code 137")) },
        )
    }

    @Test
    @DisplayName("Chỉ sắc xanh lá được tính là xanh")
    fun greenIsGreen() {
        fun green(r: Int, g: Int, b: Int) = CssColor.Rgba(r, g, b, 255, "rgb").isGreen
        assertAll(
            { assertTrue(green(0, 166, 62), "xanh đậm") },
            { assertTrue(green(0, 201, 80), "xanh tươi") },
            { assertFalse(green(231, 0, 11), "đỏ") },
            { assertFalse(green(240, 177, 0), "vàng") },
            { assertFalse(green(21, 93, 252), "xanh dương") },
            { assertFalse(green(106, 114, 130), "xám") },
            { assertFalse(green(200, 201, 0), "vàng chanh") },
            { assertFalse(green(20, 184, 166), "xanh ngọc") },
            { assertFalse(green(240, 253, 244), "nền rất nhạt") },
            { assertFalse(green(0, 0, 0), "đen") },
        )
    }

    /** Mỗi lượt chờ kéo dài 0,3 giây và dừng sớm khi một lượt đọc hết giờ, như vòng chờ của trang; [step] thay cho người thao tác. */
    private fun operator(step: () -> Unit = {}) = EdgeOperator(InstallationCheckpoints(root, "TCEDG"), { left, done ->
        val deadline = System.nanoTime() + left.toNanos()
        var met = false
        try {
            while (!met && System.nanoTime() < deadline) {
                step()
                met = done()
            }
        } catch (_: TimeoutError) {
            met = false
        }
        met
    }, WAIT, WAIT)

    private fun folders(): List<Path> = Files.list(root).use { it.toList() }
    private fun ready(label: String): Boolean = folders().any { Files.exists(it.resolve("$label.ready")) }
    private fun confirm(label: String) = folders().filter { Files.exists(it.resolve("$label.ready")) }
        .forEach { Files.writeString(it.resolve("$label.confirmed"), Instant.now().toString()) }

    private companion object {
        const val RESTORED = "PPE_RESTORED"
        const val GUIDE = "Bật lại dịch vụ."
        val START: Instant = Instant.parse("2026-12-26T07:00:00Z")
        val LIMIT: Duration = Duration.ofSeconds(10)
        val WAIT: Duration = Duration.ofMillis(300)
    }
}
