package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.Record
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.PanelPage.PageMove
import com.nextrobotics.swinefarm.pages.common.RowCount
import com.nextrobotics.swinefarm.pages.face.FaceCapturePage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.EditField
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Profile
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.SubTab
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import java.time.Instant
import java.time.LocalDate

/** Tab con Registered Profiles: bố cục, tìm lọc, sửa và quyền Operator. */
@Tag("TCFACE")
class FaceProfilesTest : FaceRecordSupport() {

    @Test
    @Tag("TCFACE_037") @Tag("HappyCase")
    @DisplayName("TCFACE_037 Bố cục Registered Profiles EN: không có Export, 11 cột, ngày, chân bảng, phân trang khớp API")
    fun TCFACE_037() {
        openModule()
        openRegistration(SubTab.PROFILES)
        assertAll(
            { assertTrue(profiles.searchHasIcon(), "Bước 2: ô tìm có icon kính lúp") },
            { assertTrue(profiles.searchIsWidest(), "Bước 2: ô tìm chiếm phần lớn chiều ngang") },
            { assertEquals(FaceProfilesPage.ALL_STATUS, profiles.selectedStatus(), "Bước 2: lọc trạng thái") },
            { assertNull(profiles.export(), "Bước 2: không có nút Export") },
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
            { assertDevShown("SF_TCFACE_EN_LIST_NOTE", 5, "câu tìm, lọc áp dụng cho toàn bộ kết quả phù hợp") },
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
    @DisplayName("TCFACE_038 Tìm theo Full Name, Description không phân biệt hoa thường, lọc Active, Disabled; màu nhãn, hồ sơ quá hạn ghi Expired")
    fun TCFACE_038() {
        val name = fixtureName()
        openModule()
        openRegistration(SubTab.PROFILES)
        val total = footer(1).total
        val row = findNamed(name, 1)
        if (row.text(Column.STATUS) != FaceProfilesPage.ACTIVE) blocked(1, "hồ sơ của $PROFILE cần Active")
        val description = row.text(Column.DESCRIPTION)
        if (description.isEmpty() || description == DASH) blocked(1, "hồ sơ của $PROFILE cần Description riêng, có dấu tiếng Việt")
        listOf(name to 2, description to 3).forEach { (text, step) ->
            search("")
            assertEquals(total, footer(step).total, "Bước $step: xóa chữ tìm thì hiện lại toàn bộ")
            search(text.lowercase())
            assertSame(listOf(name), profiles.rows().map { it.text(Column.FULL_NAME) }, "Bước $step: chỉ còn hồ sơ $name")
        }
        search("")
        assertEquals(STATUSES, profiles.statusOptions(), "Bước 4: 3 giá trị lọc")
        filter(FaceProfilesPage.DISABLED)
        assertOnlyLocked(4)
        firstPage()
        search(name)
        assertEquals(0, profiles.rows().size, "Bước 5: không còn dòng nào")
        assertEquals(0, footer(5).total, "Bước 5: chân bảng ghi 0")
        search("")
        filter(FaceProfilesPage.ALL_STATUS)
        assertEquals(total, footer(6).total, "Bước 6: bảng hiện lại toàn bộ")
        mapOf(FaceProfilesPage.ACTIVE to GREEN_TAG, FaceProfilesPage.DISABLED to DISABLED_TAG).forEach { (status, colors) ->
            val shown = findRow(6) { it.text(Column.STATUS) == status }
            assertNotNull(shown, "Bước 6: danh sách ghi nhãn $status")
            assertPaint(colors, profiles.statusPaint(shown), "Bước 6: nhãn $status")
            assertTrue(profiles.statusIsOutlined(shown), "Bước 6: nhãn $status bo góc, viền 1 px")
        }
        assertExpiredLabel(6)
        finishWithBlockers()
    }

    /**
     * Lọc Disabled chỉ còn hồ sơ đã khóa, đủ số so với API. Hồ sơ quá hạn chưa chốt nằm ở nhóm lọc nào (Q130) nên không tính vào hai phép so,
     * ca dừng ở Blocked tới khi chốt.
     */
    private fun assertOnlyLocked(step: Int) {
        val listed = allRows(step).toList()
        assertEquals(emptySet<String>(), listed.map { it.text(Column.STATUS) }.toSet() - STATUSES_WHEN_LOCKED, "Bước $step: lọc Disabled còn nhãn khác")
        assertEquals(listed.size, footer(step).total, "Bước $step: chân bảng khi lọc Disabled")
        profileNames(step)?.let { names ->
            val saved = profileRows(step).map { Record(it, names) }.map { it.text(ProfileField.STATUS) to dateOf(it.text(ProfileField.VALID_TO)) }
            val shown = listed.map { it.text(Column.STATUS) to dateOf(it.text(Column.VALID_TO)) }
            assertEquals(SavedProfiles.lockedInDate(saved, today), SavedProfiles.lockedInDate(shown, today), "Bước $step: số hồ sơ Disabled so với API")
        }
        if (listed.none { it.text(Column.STATUS) == FaceProfilesPage.DISABLED }) blocked(step, "cần ít nhất 1 hồ sơ Disabled")
        val place = if (listed.any { it.text(Column.STATUS) == FaceProfilesPage.EXPIRED }) "đang có" else "không có"
        block("Bước $step chờ chốt Q130: hồ sơ quá hạn thuộc nhóm lọc nào, web $place hồ sơ Expired khi chọn Disabled")
    }

    /** Tìm hồ sơ quá hạn theo ngày, không theo nhãn, để thấy cả trường hợp web không đổi nhãn. */
    private fun assertExpiredLabel(step: Int) {
        val expired = findRow(step) { it.text(Column.STATUS) != FaceProfilesPage.DISABLED && dateOf(it.text(Column.VALID_TO))?.isBefore(today) == true }
            ?: return block("Bước $step cần hồ sơ đã qua ngày hiệu lực")
        assertEquals(FaceProfilesPage.EXPIRED, expired.text(Column.STATUS), "Bước $step: nhãn của hồ sơ có Access Valid To ${expired.text(Column.VALID_TO)}")
        devTexts("SF_TCFACE_EXPIRED_COLORS", step, "màu nền, chữ, viền nhãn Expired")?.let { assertPaint(it, profiles.statusPaint(expired), "Bước $step: nhãn Expired") }
    }

    /** Dòng đầu tiên thỏa [matches]; bảng dừng ở trang có dòng đó. */
    private fun findRow(step: Int, matches: (Profile) -> Boolean): Profile? = allRows(step).firstOrNull(matches)

    /** Mọi dòng của danh sách đang lọc, đọc lần lượt từ trang đầu. */
    private fun allRows(step: Int): Sequence<Profile> = sequence {
        firstPage()
        while (true) {
            val rows = profiles.rows()
            if (rows.isEmpty()) return@sequence
            yieldAll(rows)
            val (current, last) = profiles.page() ?: blocked(step, "không đọc được Page x of y")
            if (current >= last) return@sequence
            settleProfiles { profiles.turnPage(PageMove.NEXT) }
            if (profiles.page()?.first != current + 1) blocked(step, "nút trang sau không mở trang ${current + 1}")
        }
    }

    private fun firstPage() {
        if (profiles.pageButton(PageMove.FIRST)?.enabled == true) settleProfiles { profiles.turnPage(PageMove.FIRST) }
    }

    private fun search(text: String) = settleProfiles { profiles.searchFor(text) }

    private fun filter(status: String) = settleProfiles { profiles.selectStatus(status) }

    @Test
    @Tag("TCFACE_039") @Tag("NegativeCase")
    @DisplayName("TCFACE_039 Hồ sơ Active, Disabled chỉ có thao tác sửa và khóa, không có Delete")
    fun TCFACE_039() {
        openModule()
        openRegistration(SubTab.PROFILES)
        filter(FaceProfilesPage.ACTIVE)
        val active = profiles.rows().firstOrNull() ?: blocked(2, "cần hồ sơ Active")
        assertColor(GRAY_TEXT, profiles.editIconColor(active), "Bước 2: icon bút")
        devTexts("SF_TCFACE_EN_LOCK", 2, "chữ hoặc gợi ý của nút khóa|kích hoạt lại")?.let {
            assertEquals(it.first(), profiles.lockText(active), "Bước 2: chữ của thao tác khóa hồ sơ")
        }
        assertNoDelete(FaceProfilesPage.ACTIVE, 2)
        filter(FaceProfilesPage.DISABLED)
        if (profiles.rows().isEmpty()) block("Bước 3 cần hồ sơ Disabled") else assertNoDelete(FaceProfilesPage.DISABLED, 3)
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
        val name = fixtureName()
        openModule()
        openRegistration(SubTab.PROFILES)
        val row = findNamed(name, 1)
        val userId = generatedId(row, 1)
        if (row.text(Column.STATUS) != FaceProfilesPage.ACTIVE || !hasBothDates(row)) blocked(1, "hồ sơ của $PROFILE cần Active và có đủ 2 ngày hiệu lực")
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
        val saved = savedJson(name, 6)
        keepProfile(userId, mapOf(EditField.FULL_NAME to profiles.editValue(EditField.FULL_NAME)))
        val draft = "Tạm $code"
        profiles.typeEdit(EditField.FULL_NAME, draft)
        assertEquals(draft, profiles.editValue(EditField.FULL_NAME), "Bước 6: ô Full Name nhận tên tạm")
        dialog.cancel()
        assertTrue(face.waitUntil { !dialog.isOpen() }, "Bước 6: Cancel đóng hộp")
        assertUnchanged(row, saved, 6)
        openEdit(findNamed(name, 7), 7)
        profiles.closeEdit()
        assertTrue(face.waitUntil { !dialog.isOpen() }, "Bước 7: X đóng hộp")
        assertUnchanged(row, saved, 7)
        finishWithBlockers()
    }

    private fun hasBothDates(row: Profile): Boolean = listOf(Column.VALID_FROM, Column.VALID_TO).all { row.text(it).matches(DATE_TEXT) }

    /** Tải lại danh sách từ đầu rồi so cả dòng trên bảng và toàn bộ hồ sơ trên API với trước khi mở hộp sửa. */
    private fun assertUnchanged(row: Profile, saved: JsonObject, step: Int) {
        search("")
        val name = row.text(Column.FULL_NAME)
        assertEquals(row.cells, findNamed(name, step).cells, "Bước $step: dòng $name không đổi")
        assertSame(saved, savedJson(name, step), "Bước $step: hồ sơ trên API không đổi")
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
        val saved = Record(savedJson(row.text(Column.FULL_NAME), step), names)
        listOf(EditField.DEPARTMENT to ProfileField.DEPARTMENT, EditField.PHONE to ProfileField.PHONE).forEach { (field, source) ->
            assertSame(saved.text(source).orEmpty(), profiles.editValue(field), "Bước $step: ô ${field.name}")
        }
    }

    /** Ảnh khuôn mặt của hồ sơ dùng cho ca này bị thay bằng mặt người A và không trả lại được, nên cần hồ sơ riêng và khóa lại khi xong. */
    @Test
    @Tag("TCFACE_041") @Tag("NegativeCase")
    @DisplayName("TCFACE_041 Hộp sửa: trống Full Name, ngày sai không lưu; trống 2 ngày lưu được; chụp ảnh mới mới được Save")
    fun TCFACE_041() {
        qaOrigin()
        requireCapture()
        requireConfig(EXPIRED_PROFILE)
        val name = fixtureName(EDIT_PROFILE, apartFrom = listOf(EXPIRED_PROFILE, PROFILE, PERSON_A, PERSON_C))
        openModule()
        openRegistration(SubTab.PROFILES)
        useThenLock(name)
        val row = findNamed(name, 1)
        if (row.text(Column.STATUS) != FaceProfilesPage.ACTIVE || !hasBothDates(row)) {
            blocked(1, "hồ sơ của $EDIT_PROFILE cần Active và có đủ 2 ngày hiệu lực; đang khóa thì cần SF_TCFACE_EN_LOCK để test tự mở lại")
        }
        openEdit(row, 1)
        keepProfile(generatedId(row, 1), listOf(EditField.FULL_NAME, EditField.VALID_FROM, EditField.VALID_TO).associateWith(profiles::editValue))
        val original = savedJson(name, 1)
        fun assertRefused(field: EditField, step: Int) {
            profiles.saveEdit()
            assertTrue(face.waitUntil { profiles.editError(field) != null }, "Bước $step: ô ${field.name} báo lỗi tại ô")
            // Hồ sơ có thể được ghi chậm nên theo dõi thêm sau khi web báo lỗi; mất tên cũng là đã đổi.
            val changed = face.waitUntil(REFUSED_WINDOW) { SavedProfiles.changed(original, profileRows(step), name) }
            assertFalse(changed, "Bước $step: không lưu, hồ sơ giữ nguyên mọi trường")
            assertTrue(dialog.isOpen(), "Bước $step: hộp còn mở")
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
        fun shown() = findNamed(name, 4).let { listOf(it.text(Column.VALID_FROM), it.text(Column.VALID_TO), it.text(Column.STATUS)) }
        assertTrue(face.waitUntil { shown() == listOf(DASH, DASH, FaceProfilesPage.ACTIVE) }, "Bước 4: 2 ngày hiện —, trạng thái Active")

        val before = findNamed(name, 5)
        val image = savedJson(name, 5)
        openEdit(before, 5)
        choosePhotoFromCamera(5)
        assertTrue(capture.waitForLiveVideo(OPEN_LIMIT), "Bước 5: khung camera phát luồng")
        assertTrue(capture.showsCamera(captureCamera()), "Bước 5: luồng của camera chụp")
        assertNotNull(capture.button(FaceCapturePage.Button.CAPTURE), "Bước 5: có nút Capture Face")
        assertSaveDisabled(5)
        captureFace(6)
        assertEquals(true, profiles.saveState()?.enabled, "Bước 6: Save bấm được khi có ảnh đạt")
        val since = Instant.now()
        saveEdit(6)
        assertTrue(face.waitUntil { findNamed(name, 6).text(Column.UPDATED) != before.text(Column.UPDATED) }, "Bước 6: LAST UPDATED đổi")
        assertUpdated(findNamed(name, 6), since, 6)
        assertSaved(name, mapOf(ProfileField.VALID_TO to null, ProfileField.STATUS to FaceProfilesPage.ACTIVE), 7)
        devTexts("SF_TCFACE_IMAGE_FIELD", 7, "tên trường ảnh khuôn mặt trong API hồ sơ, đổi giá trị khi thay ảnh")?.let { (field) ->
            assertTrue(image.get(field) != null, "Bước 7: hồ sơ có trường $field")
            assertTrue(image.get(field) != savedJson(name, 7).get(field), "Bước 7: ảnh khuôn mặt đã thay")
        }
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_044") @Tag("SecurityPermissionCase")
    @DisplayName("TCFACE_044 Operator xem, tìm, lọc hồ sơ được; không có Export, icon bút mờ, không có xóa, API sửa trả 403")
    fun TCFACE_044() {
        qaOrigin()
        requireDefaultOperator()
        val name = fixtureName()
        openModule(Role.OPERATOR)
        openRegistration(SubTab.PROFILES)
        if (findNamed(name, 2).text(Column.STATUS) != FaceProfilesPage.ACTIVE) blocked(1, "hồ sơ của $PROFILE cần Active")
        filter(FaceProfilesPage.ACTIVE)
        val row = profiles.rows().singleOrNull()
        assertNotNull(row, "Bước 2: chỉ còn một hồ sơ khi tìm và lọc Active")
        assertSame(listOf(name, FaceProfilesPage.ACTIVE), listOf(row.text(Column.FULL_NAME), row.text(Column.STATUS)), "Bước 2: hồ sơ còn lại")
        // Bảng, chân bảng đã tải xong nên không thấy nút Export nghĩa là bị ẩn, không phải chưa kịp hiện.
        footer(3)
        assertNull(profiles.export(), "Bước 3: không có nút Export")
        assertCannotEdit(row, 4)
        assertFalse(profiles.offersDelete(row), "Bước 5: không có icon thùng rác, nút Delete")
        val userId = generatedId(row, 6)
        val changed = "TC Sửa $code"
        renameCall(userId, changed, 6)?.let { call ->
            keepProfile(userId, mapOf(EditField.FULL_NAME to name))
            assertForbidden(call, 6, "API sửa hồ sơ")
        }
        val rows = profileRows(7, Role.OPERATOR)
        assertEquals(listOf(1, 0), listOf(name, changed).map { text -> rows.count { it.holds(text) } }, "Bước 7: hồ sơ giữ Full Name cũ")
        finishWithBlockers()
    }

    private companion object {
        const val WRONG_FROM = "04/11/2026"
        const val WRONG_TO = "01/11/2026"
        val STATUSES = listOf(FaceProfilesPage.ALL_STATUS, FaceProfilesPage.ACTIVE, FaceProfilesPage.DISABLED)
        /** Nhãn được phép còn khi lọc Disabled: hồ sơ quá hạn chờ chốt Q130. */
        val STATUSES_WHEN_LOCKED = setOf(FaceProfilesPage.DISABLED, FaceProfilesPage.EXPIRED)
        val DISABLED_TAG = listOf("#F3F4F6", "#364153", "#E5E7EB")
        val REMOVED_COLUMNS = setOf("REG. METHOD", "REG METHOD", "DEPARTMENT", "PHONE NUMBER", "FARM")
        val DELETE_HINT = Regex("delete|remove|xóa|xoá", RegexOption.IGNORE_CASE)
        val ISO_DATE = Regex("""\d{4}-\d{2}-\d{2}""")
    }
}
