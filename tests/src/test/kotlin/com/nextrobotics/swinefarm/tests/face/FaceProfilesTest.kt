package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.Record
import com.nextrobotics.swinefarm.core.base.BasePage.DownloadedFile
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.PanelPage.PageMove
import com.nextrobotics.swinefarm.pages.common.RowCount
import com.nextrobotics.swinefarm.pages.face.FaceCapturePage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.EditField
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Profile
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.TableFile
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

/** Tab con Registered Profiles: bố cục, tìm lọc, sửa, hết hạn, xuất file và quyền Operator. */
@Tag("TCFACE")
class FaceProfilesTest : FaceRecordSupport() {

    @Test
    @Tag("TCFACE_037") @Tag("HappyCase")
    @DisplayName("TCFACE_037 Bố cục Registered Profiles EN: thanh công cụ, 11 cột, ngày, chân bảng, phân trang khớp API")
    fun TCFACE_037() {
        openModule()
        openRegistration(SubTab.PROFILES)
        val export = profiles.export()
        assertNotNull(export, "Bước 2: có nút Export")
        assertAll(
            { assertTrue(profiles.searchHasIcon(), "Bước 2: ô tìm có icon kính lúp") },
            { assertTrue(profiles.searchIsWidest(), "Bước 2: ô tìm chiếm phần lớn chiều ngang") },
            { assertEquals(FaceProfilesPage.ALL_STATUS, profiles.selectedStatus(), "Bước 2: lọc trạng thái") },
            { assertColor(BLUE, export.paint.background, "Bước 2: nền Export") },
            { assertColor(WHITE, export.paint.color, "Bước 2: chữ Export") },
            { assertTrue(profiles.exportHasDownloadIcon(), "Bước 2: Export có icon tải") },
            { assertEquals(1, profiles.filterCount(), "Bước 2: chỉ có 1 dropdown, không có All methods, Farm") },
        )
        val headers = profiles.headers()
        assertAll(
            { assertEquals(Column.entries.size, headers.size, "Bước 3: 11 cột") },
            { assertEquals(Column.entries.mapNotNull { it.en }, headers.filterIndexed { index, _ -> index != Column.GATE.ordinal }, "Bước 3: các cột đúng thứ tự") },
            { assertDevText("SF_TCFACE_EN_GATE_HEADER", listOfNotNull(headers.getOrNull(Column.GATE.ordinal)), 3, "chữ cột cổng") },
            { assertTrue(headers.none { it.uppercase() in REMOVED_COLUMNS }, "Bước 3: không có Reg. Method, Department, Phone Number") },
            { profiles.headerStyles().forEachIndexed { index, style ->
                assertColor(HEADER_BACKGROUND, style.background, "Bước 3: nền tiêu đề ${headers[index]}")
                assertColor(GRAY_TEXT, style.color, "Bước 3: chữ tiêu đề ${headers[index]}")
            } },
        )
        val rows = profiles.rows()
        val userId = profiles.style(rows.first(), Column.USER_ID)
        assertAll(
            { assertTrue(rows.all { row -> listOf(Column.VALID_FROM, Column.VALID_TO).all { row.text(it).let { text -> text == DASH || text.matches(DATE_TEXT) } } }, "Bước 4: ngày dạng dd/mm/yyyy hoặc —") },
            { assertTrue(rows.all { it.text(Column.UPDATED).matches(UPDATED_TIME) }, "Bước 4: LAST UPDATED dạng dd/mm/yyyy hh:mm:ss") },
            { assertColor(GRAY_TEXT, profiles.style(rows.first(), Column.UPDATED)?.color, "Bước 4: chữ LAST UPDATED") },
            { assertEquals(true, userId?.monospace, "Bước 4: USER ID chữ đơn cách") },
        )
        if (rows.none { it.text(Column.VALID_FROM) == DASH && it.text(Column.VALID_TO) == DASH }) block("Bước 4 cần hồ sơ để trống 2 ngày hiệu lực ở trang đầu")
        val count = footer(5)
        val (current, last) = profiles.page() ?: blocked(5, "không đọc được Page x of y")
        assertAll(
            { assertEquals(rows.size, count.shown, "Bước 5: số hồ sơ đang hiện") },
            { assertDevShown("SF_TCFACE_EN_LIST_NOTE", 5, "câu tìm, lọc và xuất áp dụng cho toàn bộ kết quả phù hợp") },
            { assertColor(GRAY_TEXT, profiles.footerColor(), "Bước 5: chữ chân bảng") },
            { assertEquals(1, current, "Bước 5: đang ở trang 1") },
            { assertPager(first = true, last = last == 1, 5) },
        )
        if (last > 1) {
            profiles.turnPage(PageMove.LAST)
            assertTrue(face.waitUntil { profiles.page() == last to last }, "Bước 5: nút về cuối mở trang $last")
            assertPager(first = false, last = true, 5)
        } else {
            block("Bước 5 cần hơn 1 trang hồ sơ để kiểm chuyển trang")
        }
        assertEquals(count.total, profileRows(6).size, "Bước 6: tổng hồ sơ trên API bằng chân bảng")
        finishWithBlockers()
    }

    /** Nút mờ khi đang ở trang đầu hoặc trang cuối. */
    private fun assertPager(first: Boolean, last: Boolean, step: Int) = assertAll(PageMove.entries.map { move ->
        val stuck = if (move == PageMove.FIRST || move == PageMove.PREVIOUS) first else last
        Executable {
            val button = profiles.pageButton(move)
            assertNotNull(button, "Bước $step: có nút ${move.name}")
            assertEquals(!stuck, button.enabled, "Bước $step: nút ${move.name} bấm được")
            if (stuck) assertTrue(button.dimmed, "Bước $step: nút ${move.name} mờ")
        }
    })

    private fun footer(step: Int): RowCount {
        assertTrue(face.waitUntil { profiles.count() != null }, "Bước $step: chân bảng ghi Showing … of … profiles")
        return profiles.count() ?: blocked(step, "chân bảng vừa tải lại")
    }

    @Test
    @Tag("TCFACE_038") @Tag("HappyCase")
    @DisplayName("TCFACE_038 Tìm theo User ID, Description không phân biệt hoa thường, lọc 4 trạng thái; màu nhãn")
    fun TCFACE_038() {
        val userId = fixtureProfile()
        openModule()
        openRegistration(SubTab.PROFILES)
        val total = footer(1).total
        val row = findProfile(userId, 1)
        if (row.text(Column.STATUS) != FaceProfilesPage.ACTIVE) blocked(1, "hồ sơ $userId cần Active")
        val description = row.text(Column.DESCRIPTION)
        if (description.isEmpty() || description == DASH) blocked(1, "hồ sơ $userId cần Description riêng, có dấu tiếng Việt")
        listOf(userId.lowercase() to 2, description.lowercase() to 3).forEach { (text, step) ->
            search("")
            assertEquals(total, footer(step).total, "Bước $step: xóa chữ tìm thì hiện lại toàn bộ")
            search(text)
            assertEquals(listOf(userId), profiles.rows().map { it.text(Column.USER_ID) }, "Bước $step: chỉ còn $userId")
        }
        search("")
        assertEquals(STATUSES, profiles.statusOptions(), "Bước 4: 4 giá trị lọc")
        filter(FaceProfilesPage.DISABLED)
        assertStatus(FaceProfilesPage.DISABLED, 4)
        search(userId)
        assertEquals(0, profiles.rows().size, "Bước 5: không còn dòng nào")
        assertEquals(0, footer(5).total, "Bước 5: chân bảng ghi 0")
        search("")
        mapOf(FaceProfilesPage.ACTIVE to GREEN_TAG, FaceProfilesPage.DISABLED to DISABLED_TAG).forEach { (status, colors) ->
            filter(status)
            assertStatus(status, 6)
            assertPaint(colors, profiles.statusPaint(profiles.rows().first()), "Bước 6: nhãn $status")
            assertTrue(profiles.statusIsOutlined(profiles.rows().first()), "Bước 6: nhãn $status bo góc, viền 1 px")
        }
        filter(FaceProfilesPage.EXPIRED)
        val expired = profiles.rows().firstOrNull()
        if (expired == null) block("Bước 6 cần hồ sơ Expired")
        else devTexts("SF_TCFACE_EXPIRED_COLORS", 6, "màu nền, chữ, viền nhãn Expired")?.let { assertPaint(it, profiles.statusPaint(expired), "Bước 6: nhãn Expired") }
        val expiredTotal = footer(6).total
        filter(FaceProfilesPage.ALL_STATUS)
        assertEquals(total, footer(6).total, "Bước 6: bảng hiện lại toàn bộ")
        // Tổng của 3 trạng thái bằng tổng danh sách nghĩa là không có trạng thái thứ tư.
        val others = listOf(FaceProfilesPage.ACTIVE, FaceProfilesPage.DISABLED).sumOf { filter(it); footer(6).total }
        assertEquals(total, others + expiredTotal, "Bước 6: chỉ có 3 trạng thái Active, Disabled, Expired")
        finishWithBlockers()
    }

    private fun assertStatus(status: String, step: Int) {
        val rows = profiles.rows()
        if (rows.isEmpty()) blocked(step, "cần ít nhất 1 hồ sơ $status")
        assertEquals(setOf(status), rows.map { it.text(Column.STATUS) }.toSet(), "Bước $step: chỉ còn hồ sơ $status")
    }

    private fun search(text: String) = reloadList { profiles.search(text) }

    private fun filter(status: String) = reloadList { profiles.selectStatus(status) }

    private fun reloadList(action: () -> Unit) = settle({ profiles.count() to profiles.rows() }, action)

    @Test
    @Tag("TCFACE_039") @Tag("NegativeCase")
    @DisplayName("TCFACE_039 Hồ sơ Active, Disabled, Expired chỉ có thao tác sửa và khóa, không có Delete")
    fun TCFACE_039() {
        openModule()
        openRegistration(SubTab.PROFILES)
        filter(FaceProfilesPage.ACTIVE)
        val active = profiles.rows().firstOrNull() ?: blocked(2, "cần hồ sơ Active")
        assertColor(GRAY_TEXT, profiles.editIconColor(active), "Bước 2: icon bút")
        assertDevText("SF_TCFACE_EN_LOCK", listOf(profiles.lockText(active)), 2, "chữ của thao tác khóa hồ sơ")
        assertNoDelete(FaceProfilesPage.ACTIVE, 2)
        listOf(FaceProfilesPage.DISABLED, FaceProfilesPage.EXPIRED).forEach { status ->
            filter(status)
            if (profiles.rows().isEmpty()) block("Bước 3 cần hồ sơ $status") else assertNoDelete(status, 3)
        }
        finishWithBlockers()
    }

    private fun assertNoDelete(status: String, step: Int) {
        val rows = profiles.rows()
        val hints = profiles.actionHints(rows.first())
        assertAll(
            { assertTrue(rows.all { profiles.editIcon(it) != null }, "Bước $step: mọi hồ sơ $status có icon bút") },
            { assertTrue(rows.none(profiles::offersDelete), "Bước $step: hồ sơ $status không có Delete, icon thùng rác") },
            { assertEquals(2, hints.size, "Bước 4: hồ sơ $status chỉ có thao tác sửa, khóa") },
            { assertTrue(hints.none(DELETE_HINT::containsMatchIn), "Bước 4: gợi ý của hồ sơ $status không có mục xóa, đang là $hints") },
        )
    }

    @Test
    @Tag("TCFACE_040") @Tag("HappyCase")
    @DisplayName("TCFACE_040 Hộp sửa đủ ô đúng giá trị, User ID khóa, giữ ảnh hiện tại, Save mờ; Cancel, X không đổi hồ sơ")
    fun TCFACE_040() {
        qaOrigin()
        val userId = fixtureProfile()
        openModule()
        openRegistration(SubTab.PROFILES)
        val row = findProfile(userId, 1)
        openEdit(row, 2)
        val lines = profiles.editLines()
        assertAll(
            { assertTrue(dialog.isCentered(), "Bước 2: hộp ở giữa màn hình") },
            { assertTrue(dialog.coversPage(), "Bước 2: nền trang phủ tối") },
            { assertTrue(lines.any { it == userId }, "Bước 2: dòng phụ là $userId") },
            { assertDevText("SF_TCFACE_EN_EDIT_TITLE", listOf(profiles.editTitle()), 2, "tiêu đề hộp sửa") },
        )
        assertEditValues(row, 3)
        assertTrue(profiles.editIsLocked(EditField.USER_ID), "Bước 4: User ID khóa")
        val photo = devTexts("SF_TCFACE_EN_PHOTO_OPTIONS", 5, "2 lựa chọn: giữ ảnh hiện tại, chụp ảnh từ camera")
        if (photo != null) assertEquals(photo.first(), profiles.photoChoice(), "Bước 5: mặc định giữ ảnh hiện tại")
        assertFalse(capture.isShown(), "Bước 5: không hiện khung camera")
        assertSaveDisabled(5)
        val saved = savedJson(userId, 6)
        keepProfile(userId, mapOf(EditField.FULL_NAME to profiles.editValue(EditField.FULL_NAME)))
        profiles.typeEdit(EditField.FULL_NAME, "Tạm $code")
        dialog.cancel()
        assertTrue(face.waitUntil { !dialog.isOpen() }, "Bước 6: Cancel đóng hộp")
        assertEquals(row.cells, findProfile(userId, 6).cells, "Bước 6: dòng $userId không đổi")
        assertSame(saved, savedJson(userId, 6), "Bước 6: hồ sơ trên API không đổi")
        openEdit(findProfile(userId, 7), 7)
        profiles.closeEdit()
        assertTrue(face.waitUntil { !dialog.isOpen() }, "Bước 7: X đóng hộp")
        assertEquals(row.cells, findProfile(userId, 7).cells, "Bước 7: dòng $userId không đổi")
        finishWithBlockers()
    }

    private fun assertSaveDisabled(step: Int) {
        val save = profiles.saveState()
        assertNotNull(save, "Bước $step: có nút Save")
        assertTrue(save.dimmed && !save.enabled, "Bước $step: Save mờ, không bấm được")
    }

    private fun assertEditValues(row: Profile, step: Int) {
        assertEquals(emptyList<EditField>(), EditField.entries.filterNot(profiles::editHas), "Bước $step: ô còn thiếu trong hộp sửa")
        assertTrue(profiles.editIsDropdown(EditField.GATE), "Bước $step: cổng là dropdown")
        fun shown(column: Column) = row.text(column).takeUnless { it == DASH }.orEmpty()
        val expected = mapOf(
            EditField.USER_ID to shown(Column.USER_ID), EditField.FULL_NAME to shown(Column.FULL_NAME), EditField.ROLE to shown(Column.ROLE),
            EditField.GATE to shown(Column.GATE), EditField.DESCRIPTION to shown(Column.DESCRIPTION),
        )
        assertEquals(expected, expected.mapValues { profiles.editValue(it.key) }, "Bước $step: giá trị các ô")
        listOf(EditField.VALID_FROM to Column.VALID_FROM, EditField.VALID_TO to Column.VALID_TO).forEach { (field, column) ->
            val value = profiles.editValue(field)
            // Ô ngày của trình duyệt trả ISO; cách hiện của nó theo ngôn ngữ máy nên không đọc được từ trang.
            if (value.matches(ISO_DATE)) {
                assertEquals(shown(column), displayDate(LocalDate.parse(value)), "Bước $step: ngày ở ô ${field.name}")
                block("Bước $step cần xem tay ô ${field.name} hiện dd/mm/yyyy")
            } else {
                assertEquals(shown(column), value, "Bước $step: ngày ở ô ${field.name}")
            }
        }
        val names = profileNames(step) ?: return
        val saved = Record(profileRows(step).single { it.holds(row.text(Column.USER_ID)) }, names)
        listOf(EditField.DEPARTMENT to ProfileField.DEPARTMENT, EditField.PHONE to ProfileField.PHONE).forEach { (field, source) ->
            assertSame(saved.text(source).orEmpty(), profiles.editValue(field), "Bước $step: ô ${field.name}")
        }
    }

    /** Ảnh khuôn mặt của hồ sơ dùng cho ca này bị thay và không trả lại được, nên cần hồ sơ riêng của ca. */
    @Test
    @Tag("TCFACE_041") @Tag("NegativeCase")
    @DisplayName("TCFACE_041 Hộp sửa: trống Full Name, ngày sai không lưu; trống 2 ngày lưu được; chụp ảnh mới mới được Save")
    fun TCFACE_041() {
        requireRecordRun(people = true)
        val userId = fixtureProfile("SF_TCFACE_EDIT_PROFILE_ID")
        openModule()
        openRegistration(SubTab.PROFILES)
        val row = findProfile(userId, 1)
        val name = row.text(Column.FULL_NAME)
        if (row.text(Column.STATUS) != FaceProfilesPage.ACTIVE || row.text(Column.VALID_FROM) == DASH || row.text(Column.VALID_TO) == DASH) {
            blocked(1, "hồ sơ $userId cần Active và có đủ 2 ngày hiệu lực")
        }
        openEdit(row, 1)
        keepProfile(userId, listOf(EditField.FULL_NAME, EditField.VALID_FROM, EditField.VALID_TO).associateWith(profiles::editValue))
        val original = savedJson(userId, 1)
        fun assertRefused(field: EditField, step: Int) {
            profiles.saveEdit()
            assertTrue(face.waitUntil { profiles.editError(field) != null }, "Bước $step: ô ${field.name} báo lỗi tại ô")
            assertTrue(dialog.isOpen(), "Bước $step: hộp còn mở")
            assertSame(original, savedJson(userId, step), "Bước $step: không lưu, hồ sơ giữ nguyên mọi trường")
        }
        profiles.typeEdit(EditField.FULL_NAME, "")
        assertRefused(EditField.FULL_NAME, 2)
        profiles.typeEdit(EditField.FULL_NAME, name)
        profiles.typeEdit(EditField.VALID_FROM, WRONG_FROM)
        profiles.typeEdit(EditField.VALID_TO, WRONG_TO)
        assertRefused(EditField.VALID_TO, 3)
        profiles.typeEdit(EditField.VALID_FROM, "")
        profiles.typeEdit(EditField.VALID_TO, "")
        saveEdit(4)
        fun shown() = findProfile(userId, 4).let { listOf(it.text(Column.VALID_FROM), it.text(Column.VALID_TO), it.text(Column.STATUS)) }
        assertTrue(face.waitUntil { shown() == listOf(DASH, DASH, FaceProfilesPage.ACTIVE) }, "Bước 4: 2 ngày hiện —, trạng thái Active")

        val before = findProfile(userId, 5)
        val image = savedJson(userId, 5)
        openEdit(before, 5)
        val fromCamera = devTexts("SF_TCFACE_EN_PHOTO_OPTIONS", 5, "2 lựa chọn: giữ ảnh hiện tại, chụp ảnh từ camera")?.last() ?: profiles.photoOptions().last()
        profiles.choosePhoto(fromCamera)
        assertTrue(capture.waitForLiveVideo(OPEN_LIMIT), "Bước 5: khung camera phát luồng")
        assertTrue(capture.showsCamera(captureCamera()), "Bước 5: luồng của camera chụp")
        assertNotNull(capture.button(FaceCapturePage.Button.CAPTURE), "Bước 5: có nút Capture Face")
        assertSaveDisabled(5)
        captureFace(6)
        assertEquals(true, profiles.saveState()?.enabled, "Bước 6: Save bấm được khi có ảnh đạt")
        val since = Instant.now()
        saveEdit(6)
        assertTrue(face.waitUntil { findProfile(userId, 6).text(Column.UPDATED) != before.text(Column.UPDATED) }, "Bước 6: LAST UPDATED đổi")
        assertUpdated(findProfile(userId, 6), since, 6)
        assertSaved(userId, mapOf(ProfileField.VALID_TO to null, ProfileField.STATUS to FaceProfilesPage.ACTIVE), 7)
        devTexts("SF_TCFACE_IMAGE_FIELD", 7, "tên trường ảnh khuôn mặt trong API hồ sơ, đổi giá trị khi thay ảnh")?.let { (field) ->
            assertTrue(image.get(field) != null, "Bước 7: hồ sơ có trường $field")
            assertTrue(image.get(field) != savedJson(userId, 7).get(field), "Bước 7: ảnh khuôn mặt đã thay")
        }
        finishWithBlockers()
    }

    /** Dùng hồ sơ đã qua ngày hết hạn thật theo giờ Việt Nam, không đổi giờ máy. */
    @Test
    @Tag("TCFACE_042") @Tag("E2ECase")
    @DisplayName("TCFACE_042 Hồ sơ qua ngày Access Valid To thì Expired; sửa ngày về sau hôm nay thì Active lại")
    fun TCFACE_042() {
        qaOrigin()
        val userId = fixtureProfile("SF_TCFACE_EXPIRED_PROFILE_ID")
        openModule()
        openRegistration(SubTab.PROFILES)
        val row = findProfile(userId, 1)
        val validTo = row.text(Column.VALID_TO)
        if (validTo != displayDate(today.minusDays(1))) blocked(1, "hồ sơ $userId cần Access Valid To là hôm qua")
        assertEquals(FaceProfilesPage.EXPIRED, row.text(Column.STATUS), "Bước 2: trạng thái $userId")
        // Trạng thái Expired chỉ chứng minh hệ thống tự chuyển khi hồ sơ không bị sửa từ lúc ngày hiệu lực kết thúc.
        val updated = LocalDateTime.parse(row.text(Column.UPDATED), UPDATED).atZone(TimeText.VN_ZONE)
        if (updated.toLocalDate() == today) block("Bước 2 thấy Expired nhưng hồ sơ vừa sửa hôm nay: chưa chứng minh được việc tự chuyển khi qua ngày")
        openEdit(row, 3)
        keepProfile(userId, mapOf(EditField.VALID_TO to profiles.editValue(EditField.VALID_TO)))
        assertSaveDisabled(3)
        profiles.typeEdit(EditField.VALID_TO, displayDate(FAR_DATE))
        assertTrue(face.waitUntil { profiles.saveState()?.enabled == true }, "Bước 3: Save bấm được khi đã đổi ngày")
        val since = Instant.now()
        saveEdit(4)
        assertTrue(face.waitUntil { findProfile(userId, 4).text(Column.STATUS) == FaceProfilesPage.ACTIVE }, "Bước 4: trạng thái Active")
        val reopened = findProfile(userId, 4)
        assertEquals(displayDate(FAR_DATE), reopened.text(Column.VALID_TO), "Bước 4: Access Valid To")
        assertUpdated(reopened, since, 4)
        assertSaved(userId, mapOf(ProfileField.STATUS to FaceProfilesPage.ACTIVE, ProfileField.VALID_TO to displayDate(FAR_DATE)), 5)
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_043") @Tag("HappyCase")
    @DisplayName("TCFACE_043 Export báo số hồ sơ trước khi tải, file đủ dòng ở mọi trang, đủ cột; không có dòng thì chỉ còn tiêu đề")
    fun TCFACE_043() {
        openModule()
        openRegistration(SubTab.PROFILES)
        filter(FaceProfilesPage.DISABLED)
        assertStatus(FaceProfilesPage.DISABLED, 1)
        val total = footer(1).total
        val gateHeader = profiles.headers()[Column.GATE.ordinal]
        val names = profiles.rows().map { it.text(Column.FULL_NAME) }.filter { text -> text.any { it.code > 0x7F } }
        val rows = exported(total, 3)
        val header = rows.first().map(::columnName)
        val expected = Column.entries.filterNot { it == Column.FACE_IMAGE || it == Column.ACTIONS }.map { columnName(it.en ?: gateHeader) }
        fun column(name: Column): List<String> = header.indexOf(name.en).let { index -> rows.drop(1).map { it.getOrElse(index) { "" } } }
        assertEquals(expected, header, "Bước 3: cột của file")
        assertAll(
            { assertEquals(total, rows.size - 1, "Bước 3: số dòng dữ liệu bằng chân bảng") },
            { assertEquals(setOf(FaceProfilesPage.DISABLED), column(Column.STATUS).toSet(), "Bước 3: các dòng đều Disabled") },
            { assertTrue(column(Column.FULL_NAME).containsAll(names), "Bước 3: tên giữ dấu tiếng Việt (không in dữ liệu)") },
            { listOf(Column.VALID_FROM, Column.VALID_TO).forEach { date ->
                assertTrue(column(date).all { it.isEmpty() || it == DASH || it.matches(DATE_TEXT) }, "Bước 3: ${date.en} dạng dd/mm/yyyy")
            } },
        )
        if (names.isEmpty()) block("Bước 3 cần hồ sơ Disabled có tên tiếng Việt có dấu ở trang đầu")
        filter(FaceProfilesPage.ALL_STATUS)
        search("ZZZ$code")
        assertEquals(0, profiles.rows().size, "Bước 4: không có hồ sơ nào khớp")
        assertEquals(1, exported(0, 4).size, "Bước 4: file chỉ có dòng tiêu đề")
        finishWithBlockers()
    }

    /** Bấm Export, kiểm số hồ sơ báo trước, rồi xác nhận tải bằng nút do dev cho biết. */
    private fun exported(total: Int, step: Int): List<List<String>> {
        val direct: List<DownloadedFile> = profiles.pressExport(NO_DOWNLOAD_WINDOW)
        assertEquals(0, direct.size, "Bước 2: chưa tải file trước khi báo số hồ sơ")
        assertTrue(dialog.isOpen(), "Bước 2: hiện số hồ sơ sẽ xuất trước khi tải")
        val number = Regex("""(?<!\d)$total(?!\d)""")
        assertTrue(dialog.content().any { number.containsMatchIn(it.replace(",", "")) }, "Bước 2: báo $total hồ sơ sẽ xuất")
        val texts = devTexts("SF_TCFACE_EN_EXPORT_CONFIRM", 2, "tiêu đề hộp báo số hồ sơ và chữ nút xác nhận tải")
            ?: blocked(step, "cần chữ nút xác nhận tải trong SF_TCFACE_EN_EXPORT_CONFIRM")
        assertEquals(texts.first(), profiles.editTitle(), "Bước 2: tiêu đề hộp báo số hồ sơ")
        val file = profiles.confirmExport(texts.last(), DOWNLOAD_LIMIT).singleOrNull()
        assertNotNull(file, "Bước $step: tải về đúng một file")
        return (TableFile.rows(file) ?: blocked(step, "file xuất không phải CSV hoặc XLSX")).also { assertTrue(it.isNotEmpty(), "Bước $step: file có dòng tiêu đề") }
    }

    @Test
    @Tag("TCFACE_044") @Tag("SecurityPermissionCase")
    @DisplayName("TCFACE_044 Operator xem, tìm, lọc hồ sơ được; không có Export, icon bút mờ, không có xóa, API trả 403")
    fun TCFACE_044() {
        qaOrigin()
        requireDefaultOperator()
        val userId = fixtureProfile()
        openModule(Role.OPERATOR)
        openRegistration(SubTab.PROFILES)
        filter(FaceProfilesPage.ACTIVE)
        val row = findProfile(userId, 2)
        assertStatus(FaceProfilesPage.ACTIVE, 2)
        // Bảng, chân bảng đã tải xong nên không thấy nút Export nghĩa là bị ẩn, không phải chưa kịp hiện.
        footer(3)
        assertEquals(null, profiles.export(), "Bước 3: không có nút Export")
        devCall("SF_TCFACE_API_PROFILE_EXPORT", 3)?.let { assertForbidden(it, 3, "API xuất hồ sơ") }
        val edit = profiles.editIcon(row)
        assertNotNull(edit, "Bước 4: icon bút hiện")
        assertTrue(edit.dimmed && !edit.enabled, "Bước 4: icon bút mờ, không bấm được")
        profiles.pressEdit(row)
        assertFalse(face.waitUntil(NO_OPEN_WINDOW) { dialog.isOpen() }, "Bước 4: bấm không mở hộp sửa")
        assertFalse(profiles.offersDelete(row), "Bước 5: không có icon thùng rác, nút Delete")
        val name = row.text(Column.FULL_NAME)
        devCall("SF_TCFACE_API_EDIT", 6, mapOf("userId" to userId, "fullName" to "TC Sửa $code"))?.let { call ->
            keepProfile(userId, mapOf(EditField.FULL_NAME to name))
            assertForbidden(call, 6, "API sửa hồ sơ")
        }
        val saved = profileRows(7, Role.OPERATOR).singleOrNull { it.holds(userId) }
        assertNotNull(saved, "Bước 7: API có đúng một hồ sơ $userId")
        assertTrue(saved.holds(name), "Bước 7: $userId giữ Full Name cũ")
        finishWithBlockers()
    }

    private companion object {
        const val WRONG_FROM = "04/11/2026"
        const val WRONG_TO = "01/11/2026"
        val STATUSES = listOf(FaceProfilesPage.ALL_STATUS, FaceProfilesPage.ACTIVE, FaceProfilesPage.DISABLED, FaceProfilesPage.EXPIRED)
        val DISABLED_TAG = listOf("#F3F4F6", "#364153", "#E5E7EB")
        val REMOVED_COLUMNS = setOf("REG. METHOD", "REG METHOD", "DEPARTMENT", "PHONE NUMBER", "FARM")
        val DELETE_HINT = Regex("delete|remove|xóa|xoá", RegexOption.IGNORE_CASE)
        val ISO_DATE = Regex("""\d{4}-\d{2}-\d{2}""")
    }
}
