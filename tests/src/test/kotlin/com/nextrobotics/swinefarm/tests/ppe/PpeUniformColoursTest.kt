package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.spec.PpeSpec.Item
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Companion.ADD_COLOUR
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Companion.ADD_SET
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Companion.CLOSE
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Companion.HEADERS
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Companion.LIBRARY
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Companion.METHODS
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Companion.NOT_CHECKED
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Companion.NO_HUE
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Companion.SAVE
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Companion.SETS
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class PpeUniformColoursTest : PpeConfigSupport() {

    @Test
    @Tag("TCPPE_012") @Tag("HappyCase")
    @DisplayName("TCPPE_012 Hộp Uniform colours: đầu hộp, 2 cột, từng màu trong thư viện khớp API, thư viện dùng chung cho mọi camera")
    fun TCPPE_012() {
        val camera = stoppedCamera()
        val second = cameraOf("SF_TCPPE_SECOND_CAMERA_ID")
        openDialog(camera)
        val save = colours.state(SAVE)
        assertAll(
            { assertColor(BLUE, colours.shirtColor(), "Bước 2: icon áo") },
            { assertTrue(colours.hasCross(), "Bước 2: có nút X") },
            { assertTrue(colours.state(CLOSE) != null && colours.isOutlined(CLOSE), "Bước 2: Close dạng viền") },
            { assertColor(BLUE, save?.paint?.background, "Bước 2: nền Save") },
            { assertTrue(colours.hasSaveIcon(), "Bước 2: icon lưu") },
            { assertTrue(colours.shows(LIBRARY) && colours.shows(SETS), "Bước 2: 2 cột") },
        )
        assertHelp(0, 3)
        val shown = colours.colours()
        assertAll(
            { assertTrue(shown.all { it.name.isNotEmpty() && it.sets != 0 }, "Bước 3: mỗi màu có tên, số bộ bằng 0 thì ẩn") },
            { assertTrue(colours.colourLooks().all { it.swatch && it.trash }, "Bước 3: mỗi màu có ô màu và icon thùng rác") },
            { assertTrue(colours.colourLooks().all { it.range?.monospace == true && it.range?.color?.isGray == true }, "Bước 3: khoảng màu chữ đơn cách xám") },
        )
        val expected = library(4).map { colour -> colour.name to (colour.range?.let { (from, to) -> "$from–$to°" } ?: NO_HUE) }
        assertEquals(expected.sortedBy { it.first }, shown.map { it.name to it.range }.sortedBy { it.first }, "Bước 4: tên và khoảng màu khớp API")

        colours.pressCross()
        assertTrue(colours.waitUntil { !colours.isOpen() }, "Bước 5: X đóng hộp")
        select(second, 5)
        openColours(second, 5)
        assertEquals(shown, colours.colours(), "Bước 5: thư viện giống của ${camera.code}")
        closeColours(6)
        finishWithBlockers()
    }

    @Test
    @Tag("TCPPE_013") @Tag("HappyCase")
    @DisplayName("TCPPE_013 Thêm màu từ gam mẫu vào thư viện, Add colour chỉ bấm được khi đủ tên và màu, xóa màu chưa dùng qua hộp xác nhận")
    fun TCPPE_013() {
        val camera = stoppedCamera()
        val (question, confirm) = requireConfig(DELETE_COLOUR).split('|').map(String::trim).takeIf { it.size == 2 }
            ?: blocked(1, "$DELETE_COLOUR cần có câu hỏi và chữ nút xác nhận")
        val original = library(1)
        openDialog(camera)
        assertTrue(colours.hasDashedForm(), "Bước 2: khung nét đứt có ô tên màu")
        METHODS.forEachIndexed { index, method ->
            val paint = colours.state(method)?.paint
            assertNotNull(paint, "Bước 2: có nút $method")
            if (index == 0) assertPaint(CHOSEN, paint, "Bước 2: $method đang chọn")
            else assertFalse(paint.background.matches(CHOSEN.first()), "Bước 2: $method chưa chọn")
        }
        val samples = colours.samples()
        assertEquals(11, samples.size, "Bước 3: số ô mẫu")
        assertDevText("SF_TCPPE_EN_GAMUT", samples, 3, "tên 11 ô mẫu")
        assertEquals(emptyList<String>(), colours.clippedInForm(), "Bước 3: chữ bị cắt")

        colours.typeColourName(runName)
        val add = colours.state(ADD_COLOUR)
        assertTrue(add?.enabled == false && add.dimmed, "Bước 4: Add colour mờ khi chưa chọn màu")

        fun created() = library(6).filter { it.name == runName }
        onTeardown("màu $runName được xóa khỏi thư viện") {
            if (created().isNotEmpty()) {
                reopenAsAdmin(ppe, PpePage.PATH, PpePage.TITLE)
                select(camera, 9)
                openColours(camera, 9)
                deleteCreated(question, confirm, 9)
            }
            assertEquals(original, library(9), "Trả lại: thư viện màu như trước test")
        }
        colours.chooseSample(0)
        assertTrue(colours.waitUntil { colours.state(ADD_COLOUR)?.enabled == true }, "Bước 5: Add colour bấm được")
        colours.press(ADD_COLOUR)
        assertTrue(colours.waitUntil(OPEN_LIMIT) { shownColour() != null }, "Bước 5: màu $runName vào thư viện")
        assertNull(shownColour()?.sets, "Bước 5: ô số bộ ẩn")
        assertEquals(1, created().size, "Bước 6: API có màu $runName")

        deleteCreated(question, confirm, 7)
        assertEquals(0, created().size, "Bước 9: API không còn màu $runName")
        closeColours(9)
        finishWithBlockers()
    }

    private fun shownColour() = colours.colours().singleOrNull { it.name == runName }

    /** Bấm thùng rác, xác nhận và chờ màu của lần chạy này biến mất. */
    private fun deleteCreated(question: String, confirm: String, step: Int) {
        assertTrue(colours.trashColour(runName), "Bước $step: có đúng 1 thùng rác của màu $runName")
        assertTrue(colours.waitUntil { colours.asks(question) }, "Bước $step: hộp xác nhận xóa mở")
        colours.answer(question, confirm)
        assertTrue(colours.waitUntil(OPEN_LIMIT) { shownColour() == null }, "Bước ${step + 1}: màu $runName biến mất khỏi thư viện")
    }

    /** Không xác nhận hộp thoại nào: nếu web mở hộp xóa cho màu đang dùng thì TC lỗi mà thư viện chung vẫn nguyên. */
    @Test
    @Tag("TCPPE_014") @Tag("NegativeCase")
    @DisplayName("TCPPE_014 Không xóa được màu đang dùng; bỏ dòng bộ đồng phục rồi Close thì không lưu")
    fun TCPPE_014() {
        val camera = stoppedCamera()
        val used = requireConfig("SF_TCPPE_USED_COLOUR")
        val set = requireConfig("SF_TCPPE_TEST_SET")
        val original = library(1)
        val rules = savedSets(camera, 1)
        if (rules.none { it.name == set }) blocked(1, "${camera.code} cần có bộ $set")
        keepSets(camera)
        openDialog(camera)
        val shown = colours.colours()
        if ((shown.singleOrNull { it.name == used }?.sets ?: 0) < 1) blocked(1, "màu $used cần đang có bộ dùng")
        val sets = colours.sets()

        assertTrue(colours.trashColour(used), "Bước 2: có đúng 1 thùng rác của màu $used")
        val missing = devMissing("SF_TCPPE_EN_COLOUR_IN_USE", 2, "thông báo màu đang được dùng")
        assertEquals(emptyList<String>(), missing, "Bước 2: web báo màu đang được dùng")
        val question = devParts(DELETE_COLOUR, 2, 2, "câu hỏi và nút của hộp xác nhận xóa, để biết web có hỏi xóa màu đang dùng")?.first()
        val changed = colours.waitUntil(LIVE_LIMIT) {
            colours.colours() != shown || library(2) != original || question?.let(colours::asks) == true
        }
        assertFalse(changed, "Bước 2: web không hỏi xóa, màu vẫn còn trên trang và trong API suốt 5 giây")
        val index = sets.indexOfFirst { it.name == set }
        assertTrue(index >= 0, "Bước 3: bảng có dòng $set")
        colours.trashSet(index)
        assertTrue(colours.waitUntil { colours.sets() == sets.filterIndexed { i, _ -> i != index } }, "Bước 3: chỉ dòng $set biến mất")

        closeColours(4)
        assertEquals(rules, savedSets(camera, 4), "Bước 4: API vẫn giữ các bộ")
        openColours(camera, 5)
        assertTrue(colours.waitUntil(OPEN_LIMIT) { colours.sets() == sets }, "Bước 5: dòng $set vẫn còn")
        closeColours(5)
        assertEquals(original, library(5), "Bước 5: thư viện màu như lúc đầu")
        finishWithBlockers()
    }

    @Test
    @Tag("TCPPE_015") @Tag("E2ECase")
    @DisplayName("TCPPE_015 Bảng Uniform sets: thêm bộ có món để trống, Save lưu và gửi sang dịch vụ PPE, xóa bộ rồi Save")
    fun TCPPE_015() {
        val camera = stoppedCamera()
        keepSets(camera)
        val original = savedSets(camera, 1)
        openDialog(camera)
        assertHelp(1, 2)
        val sets = colours.sets()
        assertAll(
            { assertEquals(HEADERS, colours.setHeaders(), "Bước 2: cột của bảng") },
            { assertEquals(original.map { it.name }, sets.map { it.name }, "Bước 2: các bộ của ${camera.code}") },
            { assertTrue(sets.all { it.colours.size == Item.entries.size && it.hasTrash }, "Bước 2: mỗi dòng có 3 dropdown và icon thùng rác") },
        )
        colours.press(ADD_SET)
        assertTrue(colours.waitUntil { colours.sets().size == sets.size + 1 }, "Bước 3: thêm 1 dòng")
        assertTrue(colours.sets().dropLast(1) == sets && colours.sets().last().name.isEmpty(), "Bước 3: dòng trống ở cuối bảng")

        val names = colours.colours().map { it.name }
        val colour = names.first()
        colours.nameLastSet(runName)
        colours.chooseInLastSet(Item.SHIRT.ordinal, colour)
        colours.chooseInLastSet(Item.TROUSERS.ordinal, colour)
        assertEquals((names + NOT_CHECKED).sorted(), colours.optionsInLastSet(Item.BOOTS.ordinal).sorted(), "Bước 4: lựa chọn của BOOTS")
        colours.chooseInLastSet(Item.BOOTS.ordinal, NOT_CHECKED)
        assertEquals(listOf(colour, colour, NOT_CHECKED), colours.sets().last().colours, "Bước 4: màu đã chọn")

        colours.press(SAVE)
        assertSaved(5)
        assertTrue(colours.waitUntil(OPEN_LIMIT) { savedSets(camera, 6).size == original.size + 1 }, "Bước 6: API có thêm 1 bộ")
        val added = savedSets(camera, 6).singleOrNull { it.name == runName }
        assertNotNull(added, "Bước 6: API có bộ $runName")
        assertAll(
            { assertTrue(added.colours[Item.SHIRT] != null && added.colours[Item.SHIRT] == added.colours[Item.TROUSERS], "Bước 6: áo và quần có màu, giống nhau như đã chọn") },
            { assertNull(added.colours[Item.BOOTS], "Bước 6: BOOTS là null") },
            { assertEquals(original, savedSets(camera, 6).filter { it.name != runName }, "Bước 6: các bộ khác giữ nguyên") },
        )
        colours.trashSet(colours.sets().indexOfFirst { it.name == runName })
        assertTrue(colours.waitUntil { colours.sets() == sets }, "Bước 7: dòng $runName biến mất")
        colours.press(SAVE)
        assertTrue(colours.waitUntil(OPEN_LIMIT) { savedSets(camera, 8) == original }, "Bước 7, 8: API không còn bộ $runName")
        closeColours(8)
        finishWithBlockers()
    }

    private fun assertSaved(step: Int) {
        val text = devTexts("SF_TCPPE_EN_SETS_SAVED", step, "dòng báo đã lưu và gửi sang dịch vụ PPE")?.first() ?: return
        assertTrue(colours.waitUntil(OPEN_LIMIT) { colours.lineColor(text)?.isGreen == true }, "Bước $step: dòng chữ xanh xác nhận đã lưu")
    }

    private fun assertHelp(index: Int, step: Int) {
        val text = devParts("SF_TCPPE_EN_COLOURS_HELP", 2, step, "câu giải thích của 2 cột")?.get(index) ?: return
        assertTrue(colours.shows(text), "Bước $step: câu giải thích")
    }

    private fun openDialog(camera: Camera) {
        open()
        select(camera, 1)
        openColours(camera, 1)
    }

    private companion object {
        val CHOSEN = listOf("#EFF6FF", "#1447E6")
    }
}
