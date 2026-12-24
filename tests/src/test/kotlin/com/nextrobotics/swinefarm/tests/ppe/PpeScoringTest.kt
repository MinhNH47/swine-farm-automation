package com.nextrobotics.swinefarm.tests.ppe

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Entry
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Item
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Status
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class PpeScoringTest : PpeConfigSupport() {
    private val events = EventsPage()

    @Test
    @Tag("TCPPE_008") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCPPE_008 Chấm người trong vùng: đúng bộ, sai màu áo, ngoài vùng, đứng 2 phút, không người; món để trống không kiểm")
    fun TCPPE_008() {
        val camera = sampledCamera()
        val set = runName
        requireConfiguredSet(camera, set)
        openAndStart(camera)
        val before = entries(1)

        assertScored(pass(camera, 2, "person-A", "A mặc đúng bộ $set, không mang ủng của bộ khác, vào vùng rồi ra"), 2, Status.COMPLIANT, emptyList())
        assertSetNamed(shownRecent().first().detail, set, 2)
        val b = pass(camera, 3, "person-B", "B mặc áo đỏ, quần xanh công ty, vào vùng rồi ra").single()
        assertAll(
            { assertEquals(Status.NON_COMPLIANT, b.status, "Bước 3: trạng thái lượt B") },
            { assertTrue(shownRecent().first().detail.startsWith(MISSING + "Shirt"), "Bước 3: phần thiếu ghi áo") },
        )
        pass(camera, 4, "person-C", "C đứng ngoài vùng hoạt động", count = 0)
        pass(camera, 5, "person-D", "D đứng trong vùng 2 phút rồi ra")
        pass(camera, 6, "empty", "Không có người trong 1 phút", count = 0)

        val fresh = added(before, entries(7)).filter { it.camera == camera.code }
        assertEquals(3, fresh.size, "Bước 7: đúng 3 lượt mới của A, B, D")
        assertAll(
            { assertTrue(fresh.zipWithNext().all { (x, y) -> x.at >= y.at }, "Bước 7: mới nhất ở trên") },
            { assertEquals(b.id, fresh[1].id, "Bước 7: thứ tự D, B, A") },
            { assertTrue(Item.SHIRT in fresh[1].missing, "Bước 7: missingItems của B có áo") },
        )
        stop(camera, 8)
        finishWithBlockers()
    }

    /** Dev thêm bộ [set] cho lần chạy này và gỡ sau test; test chỉ đọc lại cấu hình để xác nhận. */
    private fun requireConfiguredSet(camera: Camera, set: String) {
        val original = savedSets(camera, 1)
        onTeardown("bộ $set được gỡ khỏi ${camera.code}") {
            if (savedSets(camera, 1) != original) {
                checkpoints().await(requestAction("remove-set", listOf(camera.code, "Gỡ bộ $set, giữ nguyên các bộ khác")))
                assertEquals(original, savedSets(camera, 1), "Trả lại: các bộ của ${camera.code} như trước test")
            }
        }
        confirm(1, "configure-set", listOf(camera.code, "Thêm bộ $set: áo xanh công ty, quần xanh công ty, ủng để trống"))
        val colours = savedSets(camera, 1).singleOrNull { it.name == set }?.colours ?: blocked(1, "chưa thấy bộ $set trong rules")
        if (colours[Item.SHIRT] == null || colours[Item.TROUSERS] == null || colours[Item.BOOTS] != null) {
            blocked(1, "bộ $set cần có áo, quần và để trống ủng")
        }
    }

    @Test
    @Tag("TCPPE_009") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCPPE_009 Lượt Non-compliant sinh event High, lượt Compliant không lên AI Events; đứng 30 giây 1 vi phạm, vào lại tính lượt mới")
    fun TCPPE_009() {
        val camera = sampledCamera()
        open()
        val known = latestEvents(1).map(EventResponseSpec::id).toSet()
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        if (!events.waitForRows()) blocked(1, "AI Events cần có dữ liệu để lấy mốc của box mức High")
        val box = highBox() ?: blocked(1, "chưa đọc được box $HIGH_BOX của AI Events")
        navBar.clickMenu(PpePage.TITLE)
        select(camera, 1)
        start(camera, 1)
        val unread = unreadBadge(1)
        assertScored(pass(camera, 2, "full-set", FULL_SET), 2, Status.COMPLIANT, emptyList())
        val missed = pass(camera, 2, "no-boots", NO_BOOTS)
        assertScored(missed, 2, Status.NON_COMPLIANT, listOf(Item.BOOTS))

        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        val expected = assertHighEvents(camera, known, missed, 3)
        val counted = events.waitUntil(OPEN_LIMIT) { unreadBadge(4) == unread + 1 && highBox() == box + 1 }
        val others = latestEvents(4).filter { EventResponseSpec.id(it) !in known + expected && EventResponseSpec.severity(it) != LOW }
        if (others.isNotEmpty()) block("Bước 4 chưa đo được chuông và box: nguồn khác vừa sinh ${others.size} event")
        else assertTrue(counted, "Bước 4: chuông ${unreadBadge(4)} và box $HIGH_BOX ${highBox()} phải tăng đúng 1 từ $unread và $box")

        navBar.clickMenu(PpePage.TITLE)
        assertRunning(camera, 5)
        val again = pass(camera, 5, "stay-and-return", "Người thiếu ủng đứng 30 giây trong vùng, ra, vào lại rồi ra. Ghi mốc lúc ra lần 2", count = 2)
        assertTrue(again.all { it.status == Status.NON_COMPLIANT && it.missing == listOf(Item.BOOTS) }, "Bước 5: hai lượt thiếu ủng")
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        ppe.reload()
        assertHighEvents(camera, known, missed + again, 6)

        navBar.clickMenu(PpePage.TITLE)
        stop(camera, 7)
        finishWithBlockers()
    }

    private fun latestEvents(step: Int) =
        EventResponseSpec.items(assertOk(EventApiClient(tokenOf()).use { it.list() }, step, "API events"))

    private fun highBox(): Int? = events.metrics().singleOrNull { it.label == HIGH_BOX }?.value?.filter(Char::isDigit)?.toIntOrNull()

    /**
     * Event PPE mức High mới từ [known] đúng bằng event của [entries], AI Events không có event PPE nào khác.
     * API có thể lưu event Low của lượt đủ bộ; dịch vụ AI khác cũng có thể sinh event, nên chỉ xét cùng camera và cùng loại.
     */
    private fun assertHighEvents(camera: Camera, known: Set<String?>, entries: List<Entry>, step: Int): Set<String> {
        val expected = linkedEvents(camera, entries, step)
        fun fresh() = latestEvents(step).filter { EventResponseSpec.id(it) !in known }
        assertTrue(ppe.waitUntil(OPEN_LIMIT) { fresh().map(EventResponseSpec::id).containsAll(expected) }, "Bước $step: API có event của mọi lượt thiếu ủng")
        val types = fresh().filter { EventResponseSpec.id(it) in expected }.map(EventResponseSpec::type).toSet()
        fun ofPpe(event: JsonObject) = EventResponseSpec.id(event) in expected ||
            (EventResponseSpec.camera(event) == camera.code && EventResponseSpec.type(event) in types)
        fun high() = fresh().filter { ofPpe(it) && EventResponseSpec.severity(it) == HIGH }.map(EventResponseSpec::id).toSet()
        val extra = ppe.waitUntil(LIVE_LIMIT) { (high() - expected).isNotEmpty() }
        assertAll(
            { assertFalse(extra, "Bước $step: không có thêm event PPE mức High trong 5 giây") },
            { assertEquals(expected, high(), "Bước $step: mỗi lượt thiếu ủng đúng 1 event mức High") },
        )
        assertTrue(events.waitForRows() && events.waitUntil(OPEN_LIMIT) { events.rows().map { it.id }.containsAll(expected) }, "Bước $step: AI Events hiện các event")
        val rows = events.rows().filter { it.id !in known }
        val others = fresh().filterNot(::ofPpe).map(EventResponseSpec::id)
        assertAll(
            { assertEquals(expected, rows.map { it.id }.filter { it !in others }.toSet(), "Bước $step: AI Events không có event của lượt đủ bộ") },
            { assertTrue(rows.filter { it.id in expected }.all { row -> row.values.any { HIGH in it.lines() } }, "Bước $step: nhãn $HIGH trên bảng") },
        )
        return expected
    }

    /** Mã event của [entries], đọc lại nhật ký vì event có thể gắn vào lượt chậm hơn lúc lượt hiện ra. */
    private fun linkedEvents(camera: Camera, entries: List<Entry>, step: Int): Set<String> {
        val ids = entries.map { it.id }.toSet()
        fun linked() = recent(camera, step).filter { it.id in ids }.mapNotNull { it.event }
        if (!ppe.waitUntil(OPEN_LIMIT) { linked().size == ids.size }) blocked(step, "lượt Non-compliant chưa có mã event trong API nhật ký")
        return linked().toSet().also { assertEquals(ids.size, it.size, "Bước $step: mỗi lượt có event riêng") }
    }

    private companion object {
        const val HIGH = "High"
        const val LOW = "Low"

        /** Box này đếm cả event Critical và High (TCEVT_003). */
        const val HIGH_BOX = "Critical"
    }
}
