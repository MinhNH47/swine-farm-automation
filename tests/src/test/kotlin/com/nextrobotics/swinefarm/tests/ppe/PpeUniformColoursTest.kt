package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.spec.PpeSpec.Entry
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Item
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Status
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.SetRow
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
            { assertTrue(colours.colourLooks().all { it.swatch && !it.trash }, "Bước 3: mỗi màu có ô màu, không có thao tác xóa") },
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
    @Tag("TCPPE_013") @Tag("HappyCase") @Tag("manual")
    @DisplayName("TCPPE_013 Thêm màu từ gam mẫu vào thư viện, Add colour chỉ bấm được khi đủ tên và màu, giữ màu sau khi mở lại hộp")
    fun TCPPE_013() {
        val camera = stoppedCamera()
        requireConfig(checkpointKey)
        assertTrue(library(1).none { it.name == runName }, "Bước 1: tên màu dành riêng cho lượt chạy")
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
        onTeardown("dọn màu do lượt chạy tạo") {
            if (created().isNotEmpty()) {
                confirm(8, "remove-colour", listOf("Dev gỡ màu $runName khỏi dữ liệu test và xác nhận"))
                assertTrue(colours.waitUntil(OPEN_LIMIT) { created().isEmpty() }, "Bước 8: màu test đã được gỡ")
            }
        }
        colours.chooseSample(0)
        assertTrue(colours.waitUntil { colours.state(ADD_COLOUR)?.enabled == true }, "Bước 5: Add colour bấm được")
        colours.press(ADD_COLOUR)
        assertTrue(colours.waitUntil(OPEN_LIMIT) { shownColour() != null }, "Bước 5: màu $runName vào thư viện")
        assertNull(shownColour()?.sets, "Bước 5: ô số bộ ẩn")
        assertEquals(1, created().size, "Bước 6: API có màu $runName")

        closeColours(7)
        openColours(camera, 7)
        assertNotNull(shownColour(), "Bước 7: màu vẫn có sau khi mở lại")
        assertTrue(colours.colourLooks().none { it.trash }, "Bước 7: thư viện không có thao tác xóa")
        closeColours(8)
        finishWithBlockers()
    }

    private fun shownColour() = colours.colours().singleOrNull { it.name == runName }

    @Test
    @Tag("TCPPE_014") @Tag("NegativeCase")
    @DisplayName("TCPPE_014 Không có thao tác xóa màu hoặc bộ đồng phục; đóng hộp thì không lưu thay đổi")
    fun TCPPE_014() {
        val camera = stoppedCamera()
        val used = requireConfig("SF_TCPPE_USED_COLOUR")
        val set = requireConfig("SF_TCPPE_TEST_SET")
        val unused = requireConfig("SF_TCPPE_UNUSED_COLOUR")
        if (!EnvConfig.boolean("SF_TCPPE_DELETE_TEST_ISOLATED", false)) {
            blocked(1, "cần fixture riêng do dev cấp cho hai request kiểm tra từ chối xóa")
        }
        val original = library(1)
        val rules = savedSets(camera, 1)
        if (rules.count { it.name == set } != 1 || original.count { it.name == unused } != 1) {
            blocked(1, "cần đúng một màu chưa dùng và một bộ đồng phục test")
        }
        requireConfig(checkpointKey)
        val colourDelete = deleteTemplate("SF_TCPPE_API_DELETE_COLOUR", "colour")
        val setDelete = deleteTemplate("SF_TCPPE_API_DELETE_SET", "cameraId", "set")
        onTeardown("khôi phục màu fixture nếu sản phẩm cho phép xóa") {
            if (library(5).none { it.name == unused }) {
                confirm(5, "restore-colour", listOf("Dev khôi phục màu fixture $unused với cấu hình cũ và xác nhận"))
                assertEquals(original, library(5), "Bước 5: thư viện fixture đã được khôi phục")
            }
        }
        keepSets(camera)
        openDialog(camera)
        val shown = colours.colours()
        if ((shown.singleOrNull { it.name == used }?.sets ?: 0) < 1) blocked(1, "màu $used cần đang có bộ dùng")
        val sets = colours.sets()

        if (shown.none { it.name == unused && it.sets == null }) blocked(1, "màu test cần chưa được dùng")
        assertTrue(colours.colourLooks().size == shown.size && colours.colourLooks().none { it.trash },
            "Bước 2: thư viện không có thao tác xóa")
        assertTrue(sets.none { it.hasTrash }, "Bước 3: các bộ không có thao tác xóa")
        val index = sets.indexOfFirst { it.name == set }
        assertTrue(index >= 0, "Bước 3: bảng có dòng bộ test")
        independently(
            { assertTrue(api { deleteFixture(colourDelete, mapOf("colour" to unused)) }.status in DELETE_REFUSED, "Bước 4: API từ chối xóa màu") },
            { assertTrue(api { deleteFixture(setDelete, mapOf("cameraId" to camera.code, "set" to set)) }.status in DELETE_REFUSED, "Bước 4: API từ chối xóa bộ") },
            { assertEquals(original, library(5), "Bước 5: thư viện vẫn có màu test") },
            { assertEquals(rules, savedSets(camera, 5), "Bước 5: API vẫn có bộ test") },
        )
        val shirt = sets[index].colours[Item.SHIRT.ordinal]
        val replacement = shown.map { it.name }.firstOrNull { it != shirt }
            ?: blocked(6, "cần màu áo khác để kiểm Close")
        colours.chooseInSet(index, Item.SHIRT.ordinal, replacement)
        assertEquals(replacement, colours.sets()[index].colours[Item.SHIRT.ordinal], "Bước 6: đã sửa màu áo trên hộp")
        closeColours(6)
        openColours(camera, 6)
        assertEquals(sets, colours.sets(), "Bước 6: Close giữ cấu hình ban đầu")
        assertEquals(rules, savedSets(camera, 6), "Bước 6: API giữ cấu hình ban đầu")
        closeColours(6)
        finishWithBlockers()
    }

    @Test
    @Tag("TCPPE_015") @Tag("E2ECase") @Tag("manual")
    @DisplayName("TCPPE_015 Bảng Uniform sets: thêm bộ có món để trống, Save lưu và gửi sang dịch vụ PPE, mở lại hộp thấy bộ đã lưu")
    fun TCPPE_015() {
        val camera = stoppedCamera()
        requireConfig(checkpointKey)
        val original = savedSets(camera, 1)
        openDialog(camera)
        assertHelp(1, 2)
        val sets = colours.sets()
        assertAll(
            { assertEquals(HEADERS, colours.setHeaders(), "Bước 2: cột của bảng") },
            { assertEquals(original.map { it.name }, sets.map { it.name }, "Bước 2: các bộ của ${camera.code}") },
            { assertTrue(sets.all { it.colours.size == Item.entries.size && !it.hasTrash }, "Bước 2: mỗi dòng có 3 dropdown, không có thao tác xóa") },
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

        onTeardown("dọn bộ đồng phục do lượt chạy tạo") {
            if (savedSets(camera, 8).any { it.name == runName }) {
                confirm(8, "remove-set", listOf("Dev gỡ bộ $runName của camera ${camera.code} khỏi dữ liệu test và xác nhận"))
                assertTrue(colours.waitUntil(OPEN_LIMIT) { savedSets(camera, 8) == original },
                    "Bước 8: dữ liệu bộ đồng phục trở về ban đầu")
            }
        }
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
        closeColours(7)
        openColours(camera, 7)
        assertEquals(listOf(colour, colour, NOT_CHECKED), colours.sets().singleOrNull { it.name == runName }?.colours,
            "Bước 7: bộ có màu đã chọn sau khi mở lại")
        closeColours(8)
        finishWithBlockers()
    }

    @Test
    @Tag("TCPPE_024") @Tag("AccuracyAcceptanceCase") @Tag("manual")
    @DisplayName("TCPPE_024 Hai camera chấm theo bộ riêng, lượt kế tiếp dùng màu áo và quần đã lưu")
    fun TCPPE_024() {
        val first = sampledCamera()
        val second = dedicatedCamera("SF_TCPPE_SECOND_CAMERA_ID")
        if (first.code == second.code) blocked(1, "cần hai camera PPE khác nhau")
        val oldRules = savedSets(first, 1)
        val otherRules = savedSets(second, 1)
        if (listOf(oldRules, otherRules).any { rules -> rules.size != 1 || rules.single().colours[Item.BOOTS] != null }) {
            blocked(1, "mỗi camera cần có một bộ fixture, ủng để trống")
        }
        keepSets(first)
        open()
        val firstSet = openFixtureSet(first)
        openNewTab()
        ppe.navigate(PpePage.PATH)
        assertTrue(ppe.waitForTitle(PpePage.TITLE, OPEN_LIMIT), "Bước 1: mở trang PPE ở tab thứ hai")
        val secondSet = openFixtureSet(second)
        val oldColour = firstSet.colours[Item.SHIRT.ordinal]
        val newColour = secondSet.colours[Item.SHIRT.ordinal]
        if (oldColour == newColour) blocked(1, "áo quần của hai camera cần dùng hai màu khác nhau")
        switchToTab(0)
        start(first, 1)
        switchToTab(1)
        start(second, 1, tabIndex = 1)

        fun pair(camera: Camera, step: Int, a: Status, b: Status): List<Entry> {
            val entries = listOf(
                pass(camera, step, "person-a-$step", "A mặc áo và quần màu $oldColour, đi qua vùng").single(),
                pass(camera, step, "person-b-$step", "B mặc áo và quần màu $newColour, đi qua vùng").single(),
            )
            assertEquals(listOf(a, b), entries.map { it.status }, "Bước $step: chấm đúng bộ của camera")
            return entries
        }
        switchToTab(0)
        val before = pair(first, 2, Status.COMPLIANT, Status.NON_COMPLIANT)
        switchToTab(1)
        val other = pair(second, 3, Status.NON_COMPLIANT, Status.COMPLIANT)
        switchToTab(0)
        changeOutfit(first, newColour, 4)
        assertEquals(otherRules, savedSets(second, 4), "Bước 4: bộ của camera hai giữ nguyên")
        val after = pair(first, 5, Status.NON_COMPLIANT, Status.COMPLIANT)
        val expected = (before + other + after).associate { it.id to it.status }
        val observed = entries(6).filter { it.id in expected }
        assertEquals(6, observed.size, "Bước 6: đủ sáu lượt riêng")
        assertEquals(expected, observed.associate { it.id to it.status }, "Bước 6: API trả đúng sáu trạng thái")
        assertTrue(observed.none { Item.BOOTS in it.missing }, "Bước 6: không chấm ủng")

        changeOutfit(first, oldColour, 7)
        assertEquals(oldRules, savedSets(first, 7), "Bước 7: bộ camera một về ban đầu")
        stop(first, 7)
        switchToTab(1)
        stop(second, 7)
        finishWithBlockers()
    }

    private fun openFixtureSet(camera: Camera): SetRow {
        select(camera, 1)
        openColours(camera, 1)
        val row = colours.sets().singleOrNull() ?: blocked(1, "camera cần một bộ fixture")
        if (row.colours[Item.SHIRT.ordinal] != row.colours[Item.TROUSERS.ordinal] ||
            row.colours[Item.SHIRT.ordinal] == NOT_CHECKED || row.colours[Item.BOOTS.ordinal] != NOT_CHECKED) {
            blocked(1, "áo và quần cần cùng màu, ủng để trống")
        }
        closeColours(1)
        return row
    }

    private fun changeOutfit(camera: Camera, colour: String, step: Int) {
        openColours(camera, step)
        colours.chooseInSet(0, Item.SHIRT.ordinal, colour)
        colours.chooseInSet(0, Item.TROUSERS.ordinal, colour)
        colours.press(SAVE)
        assertSaved(step)
        closeColours(step)
        openColours(camera, step)
        assertEquals(listOf(colour, colour, NOT_CHECKED), colours.sets().singleOrNull()?.colours,
            "Bước $step: cấu hình bộ đã lưu đúng màu")
        closeColours(step)
    }

    private fun deleteTemplate(key: String, vararg required: String): String {
        val template = requireConfig(key)
        if (!template.startsWith("DELETE /api/ppe/") || required.any { "{$it}" !in template }) {
            blocked(4, "$key cần có phương thức DELETE và phần điền dữ liệu fixture")
        }
        return template.removePrefix("DELETE ")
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
        val DELETE_REFUSED = setOf(403, 404, 405)
        val CHOSEN = listOf("#EFF6FF", "#1447E6")
    }
}
