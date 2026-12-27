package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.FieldError
import com.nextrobotics.swinefarm.pages.common.Frame
import com.nextrobotics.swinefarm.pages.common.PanelPage
import com.nextrobotics.swinefarm.pages.common.Paint
import java.util.regex.Pattern

/** Tab FaceID Registration: 3 tab con và form đăng ký thủ công. */
class FaceRegistrationPage(tab: Page? = null) : PanelPage(tab) {

    enum class SubTab(val en: String) {
        MANUAL("Manual Registration"),
        BATCH("Batch Upload"),
        PROFILES("Registered Profiles"),
    }

    /** Nhãn ô cổng do dev chốt nên ô này nhận theo danh sách lựa chọn, không theo nhãn. */
    enum class Field(val en: String) {
        FULL_NAME("Full Name"),
        ROLE("Role Type"),
        DEPARTMENT("Department"),
        PHONE("Phone Number"),
        VALID_FROM("Access Valid From"),
        VALID_TO("Access Valid To"),
        DESCRIPTION("Description (optional)"),
        GATE("Gate"),
    }

    // ── Tab con ───────────────────────────────────────────────────────────────

    /** 3 tab con theo thứ tự trên trang. */
    fun subTabs(): List<Pair<String, Paint>> =
        content().button(exactly(*SubTab.entries.map { it.en }.toTypedArray())).all().map { it.innerText().trim() to paintOf(it) }

    fun openSubTab(tab: SubTab) = subTab(tab).click()

    // ── Form ──────────────────────────────────────────────────────────────────

    fun waitForForm(timeoutMs: Number): Boolean = appears(control(Field.FULL_NAME), timeoutMs)

    fun hasTitle(): Boolean = title().isVisible

    /** Nhãn các ô của form theo thứ tự trên trang. */
    fun labels(): List<String> = form().locator("label:visible").allInnerTexts().map(String::trim)

    /** Ô nhập mã người dùng, nhận theo nhãn hoặc theo thuộc tính của ô không có nhãn. */
    fun hasUserIdField(): Boolean = fieldControl(form(), USER_ID).or(form().locator(USER_ID_INPUT)).filter(visible()).first().isVisible

    fun box(field: Field): BoundingBox? = shownBox(control(field))

    /** Rỗng khi ô trống hoặc dropdown đang ở dòng gợi ý. */
    fun value(field: Field): String = control(field).let { if (it.inputValue().isEmpty()) "" else shownValue(it) }

    /** Các lựa chọn có giá trị, bỏ dòng gợi ý. */
    fun options(field: Field): List<String> = (control(field).locator("option").evaluateAll(
        "options => options.filter(o => o.value !== '').map(o => o.textContent.trim())",
    ) as List<*>).map(Any?::toString)

    fun choose(field: Field, label: String) {
        control(field).selectOption(SelectOption().setLabel(label))
    }

    fun type(field: Field, value: String) {
        if (field == Field.VALID_FROM || field == Field.VALID_TO) typeDate(control(field), value) else typeInto(control(field), value)
    }

    fun error(field: Field): FieldError? = errorOf(control(field))

    fun border(field: Field): CssColor.Rgba = colorOf(control(field), "border-top-color")

    /** Ô ngày kiểu trình duyệt hiện ngày theo ngôn ngữ của máy, không theo `dd/mm/yyyy`. */
    fun usesBrowserDate(field: Field): Boolean = control(field).getAttribute("type") == "date"

    fun submit(): ControlState? = stateOf(submitButton())

    fun pressSubmit() = submitButton().click()

    /** Khung nền đỏ trong khối thông tin; null khi không có. */
    fun banner(): Frame? = bannerLocator().takeIf { it.isVisible }?.let(::frame)

    fun bannerBox(): BoundingBox? = shownBox(bannerLocator())

    fun titleBox(): BoundingBox? = shownBox(title())

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun subTab(tab: SubTab): Locator = content().button(exactly(tab.en)).first()

    private fun title(): Locator = content().getByText(exactly(TITLE)).filter(visible()).first()

    private fun form(): Locator = panel(exactly(TITLE))

    private fun control(field: Field): Locator = when (field) {
        Field.GATE -> gateSelect(form())
        Field.DESCRIPTION -> fieldControl(form(), label(field.en, "Description"))
        else -> fieldControl(form(), label(field.en))
    }

    private fun submitButton(): Locator = content().button(exactly("Register FaceID")).last()

    private fun bannerLocator(): Locator = form().locator("[class*='bg-red-50']:visible").first()

    companion object {
        const val TITLE = "PERSON INFORMATION"
        private val USER_ID = Pattern.compile("^\\s*user\\s*id\\b", Pattern.CASE_INSENSITIVE)
        private val USER_ID_INPUT = listOf("name", "id", "placeholder", "aria-label").flatMap { attribute ->
            listOf("userid", "user id", "user_id", "user-id").map { "input[$attribute*='$it' i]" }
        }.joinToString()

        /** Dropdown đầu tiên không phải Role Type. */
        internal fun gateSelect(scope: Locator): Locator =
            scope.locator("select:visible").filter(Locator.FilterOptions().setHasNotText("Visitor")).first()
    }
}
