package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.BatchUploadPage
import com.nextrobotics.swinefarm.pages.common.ControlState
import java.nio.file.Path
import java.util.regex.Pattern

/** Tab con Batch Upload: chip bước, tải file lên, kiểm tra file, đăng ký dòng hợp lệ, file mẫu. */
class VehicleBatchPage(tab: Page? = null) : BatchUploadPage(tab) {

    enum class Action(internal val pattern: Pattern) {
        VALIDATE(exactly("Validate File", "Kiểm tra file")),
        REGISTER(Pattern.compile("^\\s*(Register Valid Records|Đăng ký hồ sơ hợp lệ)( \\(\\d+\\))?\\s*$", Pattern.CASE_INSENSITIVE)),
        ERROR_REPORT(exactly("Download Error Report", "Tải báo cáo lỗi")),
        CLEAR(exactly("Clear Upload", "Xoá file đã tải", "Xóa file đã tải")),
    }

    fun waitForPanel(timeoutMs: Number): Boolean = appears(actionButton(Action.VALIDATE), timeoutMs)

    fun action(action: Action): ControlState? = stateOf(actionButton(action))

    fun canPress(action: Action): Boolean = isReady(actionButton(action))

    fun press(action: Action) = press(actionButton(action))

    // ── Tải lên ───────────────────────────────────────────────────────────────

    fun attach(file: Path) = chooseFile(fileInput(), file)

    // ── File mẫu ──────────────────────────────────────────────────────────────

    /** [text] hiện ở ngoài hàng chip bước: chip đầu tiên trùng chữ với tiêu đề khối tải mẫu. */
    fun showsOutsideChips(text: String, chips: List<String>): Boolean {
        fun shown(scope: Locator) = scope.getByText(exactly(text)).filter(visible()).count()
        return shown(content()) > shown(chip(chips.first()).locator("xpath=ancestor::*[contains(., \"${chips.last()}\")][1]"))
    }

    fun templateIconColor(): CssColor.Rgba? =
        templateCard().locator("svg").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun downloadTemplate(timeoutMs: Number): List<DownloadedFile> = collectDownloads(timeoutMs) { templateCard().click() }

    // ── Kết quả kiểm tra ──────────────────────────────────────────────────────

    fun downloadErrorReport(timeoutMs: Number): List<DownloadedFile> =
        collectDownloads(timeoutMs) { press(actionButton(Action.ERROR_REPORT)) }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun actionButton(action: Action): Locator = content().button(action.pattern).first()

    private fun fileInput(): Locator = content().locator("input[type=file]").first()

    private fun templateCard(): Locator =
        content().getByText(exactly("Download CSV Template", "Tải mẫu CSV")).first()
            .locator("xpath=ancestor-or-self::*[self::button or self::a or contains(@class,'border')][1]")

    /** Cột viết như tên cột trong file. */
    override val exampleColumn = "VEHICLE_TYPE"

    companion object {
        val CHIPS_EN = listOf(
            "Download Template", "Prepare CSV + photos", "Upload File", "Validate File", "Review Errors", "Register Valid Records",
        )
        val CHIPS_VI = listOf("Tải mẫu", "Chuẩn bị CSV", "Tải file lên", "Kiểm tra file", "Xem lỗi", "Đăng ký hồ sơ hợp lệ")
        const val TEMPLATE_NAME = "vehicles_whitelist_template.csv"
        val COLUMNS = listOf("plate", "vehicle_type", "vendor", "driver", "driver_phone", "gate", "valid_from", "valid_to", "note")
    }
}
