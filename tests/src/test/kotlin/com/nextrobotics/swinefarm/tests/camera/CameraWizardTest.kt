package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.Filter
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Step
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.sameRow
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

@Tag("TCCAM")
class CameraWizardTest : CameraFlowSupport() {

    @Test
    @Tag("TCCAM_018") @Tag("HappyCase")
    @DisplayName("TCCAM_018 Hộp thêm camera, thanh năm bước và khu vực đang có của trại")
    fun TCCAM_018() {
        openManagement()
        val initialZones = management.filterOptions(Filter.ZONE).drop(1)
        val expectedZones = labels("SF_CAM_ZONES", 2, exact = false)
        val stepOneLabels = labels("SF_CAM_EN_INFO_LABELS", 8)
        wizard.open()
        assertStep(wizard, Step.INFO, 1)
        val dialog = wizard.bounds()
        val close = wizard.closeBox()
        val (width, height) = EnvConfig.viewport
        assertNotNull(dialog, "Bước 1: hộp thêm hiện")
        assertNotNull(close, "Bước 1: nút X hiện")
        assertAll(
            { assertEquals("Add New Camera", wizard.headingText(), "Bước 1: tiêu đề hộp") },
            { assertEquals(requireConfig("SF_CAM_EN_ADD_SUBTITLE"), wizard.subtitle(), "Bước 1: phụ đề hộp") },
            { assertTrue(near(dialog.x + dialog.width / 2, width / 2.0, 3.0) &&
                near(dialog.y + dialog.height / 2, height / 2.0, 3.0) && close.x > dialog.x + dialog.width / 2,
                "Bước 1: hộp giữa màn hình và nút X ở bên phải") },
            { assertTrue(ConfirmDialogPage("Add New Camera").coversPage(), "Bước 1: nền trang phủ tối") },
        )
        checkStepBar(wizard, 0, 2)
        val marks = wizard.stepMarks()
        assertAll(
            { assertColor(ACTIVE_BLUE, marks[0].background, "Bước 3: nền số bước đang làm") },
            { assertColor(ACTIVE_BLUE, marks[0].color, "Bước 3: chữ bước đang làm") },
            { assertColor(PENDING_BACKGROUND, marks[1].background, "Bước 3: nền số bước chưa tới") },
            { assertColor(PENDING_TEXT, marks[1].color, "Bước 3: chữ bước chưa tới") },
        )
        val fields = wizard.infoFields()
        val boxes = fields.map { it.box }
        val edgeLabel = stepOneLabels[6]
        assertAll(
            { assertEquals(stepOneLabels, fields.map { it.label }, "Bước 4: đúng thứ tự các ô của bước 1") },
            {
                val required = fields.indices.filter { fields[it].label.trimEnd().endsWith('*') }
                assertEquals(listOf(0, 1, 2, 4), required, "Bước 4: chỉ tên, mã, khu vực và nhà cung cấp có dấu bắt buộc")
            },
            {
                assertTrue(boxes.size == 8 &&
                    (0..4 step 2).all { leftOf(boxes[it], boxes[it + 1]) && sameRow(boxes[it], boxes[it + 1]) } &&
                    (0..4 step 2).all { below(boxes[it + 2], boxes[it]) } && below(boxes[7], boxes[6]),
                    "Bước 4: ba hàng hai cột rồi hai hàng riêng")
                val left = boxes[0]
                val right = boxes[1]
                assertNotNull(left, "Bước 4: biên cột trái")
                assertNotNull(right, "Bước 4: biên cột phải")
                assertTrue(boxes.takeLast(2).all { box -> box != null && near(box.x, left.x, 3.0) &&
                    near(box.x + box.width, right.x + right.width, 3.0) }, "Bước 4: Edge và mô tả chiếm toàn hàng")
            },
            {
                assertTrue(fields.getOrNull(2)?.tag == "SELECT" && fields.getOrNull(4)?.tag == "INPUT" &&
                    fields.getOrNull(4)?.type == "text" && fields.getOrNull(7)?.tag == "TEXTAREA",
                    "Bước 4: khu vực là dropdown, nhà cung cấp là ô chữ và mô tả nhiều dòng")
            },
            { assertEquals(expectedZones.toSet(), wizard.zoneOptions().toSet(), "Bước 5: danh sách là các khu vực đang có của trại") },
            { assertEquals(initialZones.toSet(), wizard.zoneOptions().toSet(), "Bước 5: danh sách khớp thanh lọc") },
            {
                management.clickEdgeDisplay()
                assertTrue(setOf("Assigned", "Unassigned").any(management::edgeReadOnly) && !edgeLabel.endsWith('*'),
                    "Bước 6: bấm Edge Device không mở chọn máy, ô chỉ hiện trạng thái và không bắt buộc")
            },
        )
    }

    @Test
    @Tag("TCCAM_023") @Tag("HappyCase")
    @DisplayName("TCCAM_023 Kiểu xác thực, che mật khẩu và hai kết quả đạt")
    fun TCCAM_023() {
        openManagement()
        val fixture = addFixture()
        val authOk = requireConfig("SF_CAM_EN_AUTH_OK")
        val streamOk = requireConfig("SF_CAM_EN_STREAM_OK")
        val authLabels = labels("SF_CAM_EN_AUTH_LABELS", 3)
        openAdd(fixture)
        checkStepBar(wizard, 2, 1)
        assertAll(
            { assertEquals(authLabels, wizard.connectionLabels(), "Bước 2: nhãn và dấu bắt buộc của bước xác thực") },
            { assertEquals(setOf(BASIC_AUTH, NO_AUTH), wizard.authTypes().toSet(), "Bước 2: hai kiểu xác thực") },
            { assertEquals(true to true, wizard.credentialsVisible(), "Bước 2: hai ô thông tin xác thực") },
            { assertTrue(wizard.credentialsMasked(), "Bước 2: mật khẩu type password") },
            { assertColor(ACTIVE_BLUE, wizard.checkColor(true), "Bước 2: nền nút Test Authentications") },
            { assertTrue(wizard.streamCheckOutlined(), "Bước 2: nút Test Stream có viền") },
        )
        wizard.authType(NO_AUTH)
        assertEquals(false to false, wizard.credentialsVisible(), "Bước 3: No Auth ẩn hai ô")
        enterBasic(wizard, fixture)
        assertTrue(wizard.credentialsMasked() && wizard.credentialsVisible() == (true to true),
            "Bước 4: Basic Auth hiện lại hai ô, mật khẩu có che")
        checkResult(wizard, true, authOk, 5)
        val style = wizard.resultStyle(authOk)
        assertNotNull(style, "Bước 5: có khung và chi tiết kết quả xác thực")
        assertAll(
            { assertTrue(style.checkIcon && style.directlyBelow, "Bước 5: dấu tick và khung ngay dưới nút") },
            { assertTrue(wizard.resultDetailContains(authOk, fixture.ip, RTSP_PORT), "Bước 5: chi tiết ghi đúng IP và cổng") },
            { assertColor(RESULT_BACKGROUND, style.background, "Bước 6: nền khung đạt") },
            { assertColor("#0D542B", style.title, "Bước 6: màu tiêu đề") },
            { assertColor(RESULT_TEXT, style.detail, "Bước 6: màu chi tiết") },
            { assertColor(PASS_GREEN, style.icon, "Bước 6: màu tick") },
        )
        checkResult(wizard, false, streamOk, 7)
        assertTrue(wizard.resultDetailContains(streamOk, requireConfig("SF_CAM_EN_STREAM_DETAIL_OK")),
            "Bước 7: chi tiết luồng phản hồi đạt")
        closeEditor(step = 8)
        assertFalse(management.hasCamera(fixture.id), "Bước 8: đóng mà không lưu camera")
    }

    @Test
    @Tag("TCCAM_024") @Tag("NegativeCase")
    @DisplayName("TCCAM_024 Xác minh 2 nút \"Test Authentications\", \"Test Stream\" ở bước 3 (Authentications) lỗi thì hiện khung lỗi ghi loại lỗi (sai tài khoản, sai luồng, không kết nối được camera) và nút \"Add Camera & Deploy to Edge\" ở bước 5 (Confirm) bị khóa, không thêm được camera.")
    fun TCCAM_024() {
        openManagement()
        val fixture = addFixture()
        val missingIp = emptyIp()
        val credentialError = requireConfig("SF_CAM_EN_AUTH_BAD_CREDENTIALS")
        val streamError = requireConfig("SF_CAM_EN_STREAM_ERROR")
        val connectionError = requireConfig("SF_CAM_EN_AUTH_UNREACHABLE")
        val authOk = requireConfig("SF_CAM_EN_AUTH_OK")
        val failedStates = labels("SF_CAM_EN_CONFIRM_FAILED", 2)
        val checkLabels = confirmCheckLabels()
        val previous = requireConfig("SF_CAM_EN_PREVIOUS")
        openAdd(fixture)
        wizard.authType(BASIC_AUTH)
        wizard.enterCredentials(fixture.username, "sai-$runId")
        checkResult(wizard, true, credentialError, 2)
        assertFalse(wizard.resultVisible(authOk), "Bước 2: không hiện khung xanh khi sai tài khoản")
        checkResult(wizard, false, streamError, 3)
        toConfirm(wizard, Step.AUTH, 4)
        assertAll(
            { assertTrue(checkSummaryStates(wizard, checkLabels, failedStates), "Bước 5: hai dòng kết quả lỗi") },
            { assertTrue(wizard.submitDisabled(), "Bước 5: nút xác nhận hiện và có thuộc tính disabled khi kiểm tra lỗi") },
        )
        repeat(3) { wizard.previous(previous) }
        assertStep(wizard, Step.CONNECTION, 6)
        wizard.enterIp(missingIp)
        next(wizard, Step.AUTH, 6)
        wizard.enterCredentials(fixture.username, fixture.password)
        checkResult(wizard, true, connectionError, 7)
        wizard.previous(previous)
        assertStep(wizard, Step.CONNECTION, 8)
        wizard.enterIp(fixture.ip)
        val badStream = (fixture.mainStream ?: blocked(8, "thiếu SF_TEST_CAMERA_RTSP_URL")) + "-sai"
        wizard.replaceMainStream(badStream)
        next(wizard, Step.AUTH, 8)
        wizard.fillAuthentication(fixture)
        checkResult(wizard, true, authOk, 9)
        val style = wizard.resultStyle(authOk)
        assertNotNull(style, "Bước 9: có khung xác thực thành công")
        assertColor(RESULT_BACKGROUND, style.background, "Bước 9: khung xanh")
        assertFalse(wizard.resultVisible(streamError), "Bước 9: kết quả cũ phải được xóa khi đổi luồng")
        checkResult(wizard, false, streamError, 9)
        toConfirm(wizard, Step.AUTH, 10)
        assertTrue(wizard.summaryCheckHasState(checkLabels.last(), failedStates.last()), "Bước 10: dòng luồng báo lỗi")
        assertTrue(wizard.submitDisabled(), "Bước 10: nút thêm có disabled")
        closeEditor(step = 11)
        assertFalse(management.hasCamera(fixture.id), "Bước 11: chưa tạo camera")
    }

    @Test
    @Tag("TCCAM_025") @Tag("HappyCase")
    @DisplayName("TCCAM_025 Năm mô hình AI, chọn nhiều và xem trước pipeline")
    fun TCCAM_025() {
        openManagement()
        val fixture = addFixture()
        val preview = labels("SF_CAM_EN_PIPELINE_PREVIEW", 5)
        val previewTitle = requireConfig("SF_CAM_EN_PIPELINE_PREVIEW_TITLE")
        openAdd(fixture)
        enterBasic(wizard, fixture)
        next(wizard, Step.AI, 1)
        assertAll(
            { assertTrue(wizard.selectionCounter(0), "Bước 2: Select AI Models hiển thị số 0") },
            { assertEquals(MODELS, wizard.modelNames().toSet(), "Bước 2: đủ năm mô hình đã chốt") },
            { assertEquals(MODELS.size, wizard.modelNames().size, "Bước 2: năm thẻ") },
            { assertTrue(MODELS.all(wizard::modelHasIconAndCheckbox), "Bước 2: mỗi thẻ có icon và ô tick") },
        )
        wizard.setModel(PPE, true)
        wizard.setModel(PIG_COUNTING, true)
        assertTrue(wizard.selectionCounter(2) && wizard.modelSelected(PPE) && wizard.modelSelected(PIG_COUNTING),
            "Bước 3: hai mô hình đã chọn")
        val style = wizard.modelStyle(PPE)
        assertAll(
            { assertColor("#EFF6FF", style.background, "Bước 4: nền thẻ đã chọn") },
            { assertColor("#2B7FFF", style.border, "Bước 4: viền thẻ đã chọn") },
            { assertColor("#2563EB", style.check, "Bước 4: ô tick") },
            { assertTrue(wizard.previewInOrder(previewTitle, preview), "Bước 5: năm ô pipeline đúng thứ tự và dấu nối") },
        )
        wizard.setModel(PPE, false)
        assertTrue(wizard.selectionCounter(1) && !wizard.modelSelected(PPE), "Bước 6: bỏ PPE còn một mô hình")
        closeEditor(step = 7)
        assertFalse(management.hasCamera(fixture.id), "Bước 7: không lưu camera")
    }

    @Test
    @Tag("TCCAM_026") @Tag("HappyCase")
    @DisplayName("TCCAM_026 Tóm tắt thêm camera sau hai kiểm tra đạt")
    fun TCCAM_026() {
        openManagement()
        val fixture = addFixture()
        val cameraLabels = labels("SF_CAM_EN_SUMMARY_CAMERA", 8)
        val connectionLabels = labels("SF_CAM_EN_SUMMARY_CONNECTION", 10)
        val checkLabels = confirmCheckLabels()
        val expectedChecks = labels("SF_CAM_EN_CONFIRM_OK", 2)
        val edgeText = requireConfig("SF_CAM_EN_SUMMARY_EDGE")
        val aiCounter = requireConfig("SF_CAM_EN_SUMMARY_AI_TWO")
        openAdd(fixture)
        enterBasic(wizard, fixture)
        checkSuccess(wizard, 2)
        next(wizard, Step.AI, 3)
        wizard.setModel(PPE, true)
        wizard.setModel(PIG_COUNTING, true)
        assertTrue(wizard.selectionCounter(2), "Bước 3: hai mô hình đã chọn")
        next(wizard, Step.CONFIRM, 4)
        checkStepBar(wizard, 4, 4)
        val expectedCamera = listOf(fixture.name, fixture.id, fixture.zone, EMPTY, fixture.vendor, EMPTY, edgeText, EMPTY)
        val expectedConnection = listOf(RTSP, fixture.ip, RTSP_PORT, fixture.mainStream, EMPTY, BASIC_AUTH, fixture.username)
        assertAll(
            { assertTrue(wizard.summaryReadOnly() && cameraLabels.map(wizard::summaryItem) == expectedCamera,
                "Bước 5: tám dòng thông tin chỉ đọc, đúng dữ liệu và dấu gạch") },
            { assertTrue(connectionLabels.take(7).map(wizard::summaryItem) == expectedConnection,
                "Bước 6: các giá trị kết nối và tài khoản khớp dữ liệu") },
            {
                val masked = wizard.summaryItem(connectionLabels[7])
                assertTrue(!masked.isNullOrBlank() && masked.all { it in MASKED_CHARS } &&
                    !wizard.text().contains(fixture.password), "Bước 6: mật khẩu chỉ hiện ký tự che")
            },
            {
                assertTrue(checkSummaryStates(wizard, checkLabels, expectedChecks),
                    "Bước 7: xác thực và luồng đều hiện kết quả đạt ở đúng dòng")
                checkLabels.zip(expectedChecks).forEach { (label, state) ->
                    val colors = wizard.summaryCheckStyle(label, state)
                    assertNotNull(colors, "Bước 7: nhãn kết quả trong dòng $label")
                    assertColor("#DCFCE7", colors.first, "Bước 7: nền nhãn kiểm tra đạt")
                    assertColor(RESULT_TEXT, colors.second, "Bước 7: chữ nhãn kiểm tra đạt")
                }
            },
            { assertTrue(wizard.confirmedModels(setOf(PPE, PIG_COUNTING), aiCounter), "Bước 8: hai nhãn AI màu tím") },
            { assertTrue(wizard.submitEnabled() && wizard.confirmIcon().orEmpty().contains("upload") &&
                requireConfig("SF_CAM_EN_PREVIOUS") in wizard.footerButtons() && CANCEL in wizard.footerButtons(),
                "Bước 8: nút trước, hủy và xác nhận có icon tải lên") },
            { assertColor(PASS_GREEN, wizard.confirmStyle(), "Bước 8: nền nút thêm") },
        )
        closeEditor(step = 9)
        assertFalse(management.hasCamera(fixture.id), "Bước 9: không lưu camera")
    }

    @Test
    @Tag("TCCAM_028") @Tag("HappyCase")
    @DisplayName("TCCAM_028 Hộp sửa điền sẵn, mã camera khóa")
    fun TCCAM_028() {
        openManagement()
        val fixture = editFixture(1)
        val id = fixture.identity.orEmpty()
        val title = requireConfig("SF_CAM_EN_EDIT_TITLE")
        val description = requireConfig("SF_CAM_EN_DESCRIPTION")
        val location = requireConfig("SF_CAM_EN_LOCATION")
        val model = requireConfig("SF_CAM_EN_MODEL")
        val placeholders = labels("SF_CAM_EN_EDIT_PLACEHOLDERS", 2)
        openEdit(id, 1)
        checkStepBar(wizard, 0, 1)
        val basics = wizard.basics()
        assertAll(
            { assertEquals(title, wizard.headingText(), "Bước 2: tiêu đề hộp sửa") },
            { assertEquals(requireConfig("SF_CAM_EN_EDIT_SUBTITLE"), wizard.subtitle(), "Bước 2: phụ đề hộp sửa") },
            { assertTrue(wizard.fieldValue(description) == fixture.description.orEmpty(), "Bước 2: mô tả đã lưu") },
            { assertTrue(wizard.idReadOnly(), "Bước 3: mã camera bị khóa") },
            { assertColor("#F3F4F6", wizard.idBackground(), "Bước 3: nền mã camera") },
            { assertColor("#6A7282", wizard.idColor(), "Bước 3: chữ mã camera") },
        )
        wizard.tryChangeId()
        assertTrue(wizard.basics().id == id, "Bước 3: gõ không đổi mã camera")
        assertAll(
            { assertEquals(placeholders, listOf(wizard.placeholder(location), wizard.placeholder(model)), "Bước 4: placeholder hai ô trống") },
            { assertTrue(wizard.fieldValue(location).isEmpty() && wizard.fieldValue(model).isEmpty(), "Bước 4: vị trí và mẫu còn trống") },
            { assertTrue(management.edgeReadOnly("Assigned"), "Bước 4: Edge đã gán không đổi được") },
        )
        next(wizard, Step.CONNECTION, 5)
        val fresh = byId(id, 6)
        assertAll(
            { assertTrue(basics.name == fresh.name && basics.id == fresh.cameraId && basics.zone == fresh.zone &&
                basics.vendor == fresh.vendor, "Bước 6: thông tin cơ bản khớp API") },
            { assertTrue(wizard.protocol() == fresh.protocol && wizard.ipValue() == fresh.ip && wizard.portValue() == fresh.port,
                "Bước 6: giao thức, IP và cổng đã lưu") },
            { assertTrue(wizard.fieldValue("Main Stream URL") == (fresh.mainStream ?: fixture.mainStream),
                "Bước 5: URL luồng đã lưu") },
        )
        closeEditor(step = 7)
    }

    @Test
    @Tag("TCCAM_029") @Tag("HappyCase")
    @DisplayName("TCCAM_029 Xác thực hộp sửa dùng thông tin đã lưu hoặc giá trị mới")
    fun TCCAM_029() {
        qaOrigin()
        openManagement()
        val id = editFixture(1).identity.orEmpty()
        val authOk = requireConfig("SF_CAM_EN_AUTH_OK")
        val streamOk = requireConfig("SF_CAM_EN_STREAM_OK")
        val authBad = requireConfig("SF_CAM_EN_AUTH_BAD_CREDENTIALS")
        val storedDetail = requireConfig("SF_CAM_EN_STREAM_STORED_DETAIL")
        val username = requireConfig("SF_CAM_EDIT_USER")
        openAuthentication(id, 1)
        checkBlankCredentials(2)
        checkResult(wizard, true, authOk, 3)
        checkResult(wizard, false, streamOk, 4)
        assertTrue(wizard.resultDetailContains(streamOk, storedDetail), "Bước 4: xác nhận dùng kết nối và tài khoản đã lưu")
        wizard.enterCredentials(username, "sai-$runId")
        checkResult(wizard, true, authBad, 5)
        closeEditor(step = 6)
        openAuthentication(id, 6)
        checkBlankCredentials(6)
        checkResult(wizard, true, authOk, 6)
        closeEditor(step = 6)
    }

    @Test
    @Tag("TCCAM_030") @Tag("E2ECase")
    @DisplayName("TCCAM_030 Giữ, thay và hoàn nguyên thông tin xác thực camera")
    fun TCCAM_030() {
        qaOrigin()
        openManagement()
        val id = editFixture(1, forMutation = true).identity.orEmpty()
        val username = requireConfig("SF_CAM_EDIT_USER")
        val original = requireConfig("SF_CAM_EDIT_PASS")
        val wrong = "sai-$runId"
        needFixture(wrong != original, "mật khẩu mẫu phải khác mật khẩu đúng")
        val passed = requireConfig("SF_CAM_EN_AUTH_OK")
        val failed = requireConfig("SF_CAM_EN_AUTH_BAD_CREDENTIALS")
        openAuthentication(id, 1)
        checkBlankCredentials(1)
        checkResult(wizard, true, passed, 1)
        closeEditor(step = 1)
        openAuthentication(id, 1)
        wizard.enterCredentials(username, original)
        checkResult(wizard, true, passed, 1)
        closeEditor(step = 1)
        openAuthentication(id, 1)
        checkBlankCredentials(1)
        toConfirm(wizard, Step.AUTH, 2)
        AutoCloseable {
            if (wizard.isOpen()) closeEditor(step = 8)
            openAuthentication(id, 8)
            wizard.enterCredentials(username, original)
            toConfirm(wizard, Step.AUTH, 8)
            saveEdit(wizard, 8)
            openAuthentication(id, 9)
            checkBlankCredentials(9)
            checkResult(wizard, true, passed, 9)
            closeEditor(step = 10)
        }.use {
            saveEdit(wizard, 2)
            assertTrue(management.hasCamera(id), "Bước 2: camera còn sau khi lưu hai ô trống")
            openAuthentication(id, 3)
            checkResult(wizard, true, passed, 3)
            wizard.enterCredentials(username, wrong)
            toConfirm(wizard, Step.AUTH, 4)
            saveEdit(wizard, 4)
            openAuthentication(id, 5)
            checkBlankCredentials(5)
            checkResult(wizard, true, failed, 6)
            val response = cameraResult(7)
            assertAll(
                { assertFalse(CameraListSpec.exposesPassword(response), "Bước 7: API không trả trường password") },
                { assertFalse(CameraListSpec.containsCredentialValue(response, wrong), "Bước 7: API không chứa mật khẩu thử") },
            )
            closeEditor(step = 7)
        }
    }

    private fun openAuthentication(id: String, step: Int) {
        openEdit(id, step)
        next(wizard, Step.CONNECTION, step)
        next(wizard, Step.AUTH, step)
    }

    private fun checkBlankCredentials(step: Int) {
        val placeholder = requireConfig("SF_CAM_EN_EDIT_CREDENTIAL_PLACEHOLDER")
        assertAll(
            { assertTrue(wizard.credentialsEmpty(), "Bước $step: thông tin xác thực đã lưu không hiện lại") },
            { assertTrue(wizard.credentialsMasked(), "Bước $step: ô mật khẩu được che") },
            { assertTrue(wizard.connectionLabels().none { it.endsWith('*') }, "Bước $step: hai ô không bắt buộc") },
            { assertEquals(listOf(placeholder, placeholder), wizard.credentialPlaceholders(), "Bước $step: placeholder giữ thông tin đã lưu") },
        )
    }

    private fun checkStepBar(view: CameraWizardPage, active: Int, step: Int) {
        val marks = view.stepMarks()
        assertAll(
            { assertEquals(Step.entries.map { it.title }, marks.map { it.title }, "Bước $step: thứ tự năm bước") },
            { assertTrue(marks.withIndex().all { (i, mark) -> mark.round &&
                if (i < active) mark.tickColor?.matches(PASS_GREEN) == true
                else mark.tickColor == null && mark.number == (i + 1).toString() },
                "Bước $step: số trong vòng tròn hoặc dấu tick xanh ở bước đã xong") },
            { assertEquals(4, view.stepSeparators(), "Bước $step: bốn dấu phân cách") },
        )
    }

    private fun labels(key: String, size: Int, exact: Boolean = true): List<String> {
        val entries = requireConfig(key).split('|').map(String::trim).filter(String::isNotEmpty)
        needFixture(if (exact) entries.size == size else entries.size >= size, "$key chưa đủ nhãn theo thứ tự")
        return entries
    }

    private companion object {
        const val NO_AUTH = "No Auth"
        const val CANCEL = "Cancel"
        const val EMPTY = "—"
        const val ACTIVE_BLUE = "#155DFC"
        const val PASS_GREEN = "#00A63E"
        const val PENDING_BACKGROUND = "#E5E7EB"
        const val PENDING_TEXT = "#99A1AF"
        const val RESULT_BACKGROUND = "#F0FDF4"
        const val RESULT_TEXT = "#008236"
        const val MASKED_CHARS = "•●*"
        val MODELS = setOf("FaceID Access Control", "Vehicle Access Control", PIG_COUNTING, PPE, FACE_MONITORING)
    }
}
