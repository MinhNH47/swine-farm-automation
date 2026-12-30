package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.FieldError
import com.nextrobotics.swinefarm.pages.common.PanelPage
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.nio.file.Path

/** Tab Vehicle Registration: 3 tab con và form đăng ký thủ công. */
class VehicleRegistrationPage(tab: Page? = null) : PanelPage(tab) {

    enum class SubTab(val en: String, val vi: String) {
        MANUAL("Manual Registration", "Đăng ký thủ công"),
        BATCH("Batch Upload", "Đăng ký hàng loạt"),
        VEHICLES("Registered Vehicles", "Phương tiện đã đăng ký"),
    }

    enum class Field(val en: String, val vi: String) {
        PLATE("License Plate", "Biển số xe"),
        TYPE("Vehicle Type", "Loại xe"),
        VENDOR("Vendor / Company", "Nhà cung cấp / Công ty"),
        DRIVER("Driver", "Lái xe"),
        PHONE("Driver Phone", "Số điện thoại tài xế"),
        GATE("Gate", "Cổng"),
        VALID_FROM("Valid from", "Hiệu lực từ"),
        VALID_TO("Valid to", "Hiệu lực đến"),
        NOTE("Note", "Ghi chú"),
    }

    data class SubTabState(val text: String, val paint: Paint)

    fun subTabs(): List<SubTabState> = SubTab.entries.mapNotNull { tab ->
        subTab(tab).takeIf { it.isVisible }?.let { SubTabState(it.innerText().trim(), paintOf(it)) }
    }

    fun openSubTab(tab: SubTab) = subTab(tab).click()

    fun waitForForm(timeoutMs: Number): Boolean = appears(control(Field.PLATE), timeoutMs)

    fun showsHeading(text: String): Boolean = content().getByText(text, Locator.GetByTextOptions().setExact(true)).first().isVisible

    fun has(field: Field): Boolean = control(field).isVisible

    fun labelText(field: Field): String = labelOf(field).innerText().trim()

    /** Ô được đánh dấu cần nhập, kể cả khi trình duyệt chỉ báo lỗi ở ô đầu tiên. */
    fun isRequired(field: Field): Boolean =
        control(field).evaluate("e => e.required || e.getAttribute('aria-required') === 'true'") == true

    fun box(field: Field) = boxOf(control(field))

    fun placeholder(field: Field): String? = control(field).getAttribute("placeholder")

    /** Dòng chữ ngay dưới ô. */
    fun noteUnder(field: Field): String =
        control(field).locator("xpath=following::p[1]").takeIf { it.isVisible }?.innerText()?.trim().orEmpty()

    /** Chữ đang hiện trong ô; ô chọn trả tên lựa chọn. */
    fun value(field: Field): String = shownValue(control(field))

    fun options(field: Field): List<String> = control(field).locator("option").allTextContents().map(String::trim)

    /** Cổng đầu tiên, bỏ qua lựa chọn gợi ý (chuỗi rỗng, gạch ngang hoặc dạng "Select …"); null khi không có cổng. */
    fun firstGate(): String? =
        options(Field.GATE).firstOrNull { it.isNotEmpty() && !it.startsWith("Select", ignoreCase = true) && it != "—" }

    fun choose(field: Field, label: String) {
        control(field).selectOption(SelectOption().setLabel(label))
    }

    fun type(field: Field, value: String) = withoutValue("ô ${field.en}") {
        if (field == Field.VALID_FROM || field == Field.VALID_TO) typeDate(control(field), value) else typeInto(control(field), value)
    }

    fun leave(field: Field) = control(field).blur()

    fun error(field: Field): FieldError? = errorOf(control(field))

    fun hasError(field: Field): Boolean = hasError(control(field))

    /** Ô ngày kiểu trình duyệt hiện ngày theo ngôn ngữ của máy, không theo `dd/mm/yyyy`. */
    fun usesBrowserDate(field: Field): Boolean = control(field).getAttribute("type") == "date"

    fun submit(): ControlState? = stateOf(submitButton())

    fun pressSubmit() = submitButton().click()

    /** Bấm vào nút đăng ký kể cả khi nút đang khóa. */
    fun forceSubmit() = press(submitButton())

    fun clippedTexts(): List<String> = clippedTexts(content())

    // ── Ảnh biển số, khung lưu ý ──────────────────────────────────────────────

    fun photoPanel(): Paint = paintOf(photo())

    fun photoLines(): List<String> = photo().visibleLines()

    fun photoBox() = boxOf(photo())

    fun attachPhoto(file: Path) = chooseFile(photoInput(), file)

    /** Kích thước ảnh đang xem trước; null khi chưa có ảnh. */
    fun previewSize(): Pair<Int, Int>? {
        val sizes = photo().locator("img:visible").first().evaluateAll("es => es.map(e => [e.naturalWidth, e.naturalHeight])") as List<*>
        return (sizes.firstOrNull() as List<*>?)?.let { (width, height) -> (width as Number).toInt() to (height as Number).toInt() }
    }

    fun adviceBackground(): CssColor.Rgba? = advice().takeIf { it.isVisible }?.let { colorOf(it, "background-color") }

    fun adviceTitleColor(): CssColor.Rgba = colorOf(advice().locator("h3, h4, p, span").first(), "color")

    fun adviceHasShield(): Boolean = advice().locator("svg[class*='lucide-shield']").first().isVisible

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun subTab(tab: SubTab): Locator = content().button(exactly(tab.en, tab.vi)).first()

    private fun labelOf(field: Field): Locator = content().locator("label:visible").getByText(label(field.en, field.vi))
        .or(content().locator("label:visible").filter(Locator.FilterOptions().setHasText(label(field.en, field.vi)))).first()

    private fun control(field: Field): Locator =
        labelOf(field).locator("xpath=ancestor::*[.//input or .//select or .//textarea][1]").locator("input, select, textarea").first()

    private fun submitButton(): Locator = content().button(exactly("Register Vehicle", "Đăng ký phương tiện"))
        .filter(having("svg")).last()

    private fun photo(): Locator = content().getByText(exactly("PLATE PHOTO (OPTIONAL)", "ẢNH BIỂN SỐ (KHÔNG BẮT BUỘC)")).first()
        .locator("xpath=ancestor-or-self::*[contains(@class,'bg-gray-900')][1]")

    private fun photoInput(): Locator = content().locator("input[type=file]").first()

    private fun advice(): Locator = innermost(content(), having("svg[class*='lucide-shield']"), having("li, p"))

    companion object {
        val TYPES_EN = listOf("Truck", "Feed truck", "Pig transport", "Pickup", "Motorbike", "Car")
        val TYPES_VI = listOf("Xe tải", "Xe chở cám", "Xe chở heo", "Xe bán tải", "Xe máy", "Ô tô")
        const val PLATE_HINT = "e.g. 60C-12345"
        const val DATE_HINT = "dd/mm/yyyy"
    }
}
