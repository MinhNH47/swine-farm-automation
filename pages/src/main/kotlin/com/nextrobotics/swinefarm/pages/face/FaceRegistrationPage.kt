package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.FieldError
import com.nextrobotics.swinefarm.pages.common.Frame
import com.nextrobotics.swinefarm.pages.common.PanelPage
import com.nextrobotics.swinefarm.pages.common.Paint
import java.util.regex.Pattern

/** Tab FaceID Registration: 3 tab con, form đăng ký thủ công và hộp hỏi ghi đè. */
class FaceRegistrationPage(tab: Page? = null) : PanelPage(tab) {

    enum class SubTab(val en: String) {
        MANUAL("Manual Registration"),
        BATCH("Batch Upload"),
        PROFILES("Registered Profiles"),
    }

    /** Nhãn ô cổng do dev chốt nên ô này nhận theo danh sách lựa chọn, không theo nhãn. */
    enum class Field(val en: String) {
        USER_ID("User ID"),
        FULL_NAME("Full Name"),
        ROLE("Role Type"),
        DEPARTMENT("Department"),
        PHONE("Phone Number"),
        VALID_FROM("Access Valid From"),
        VALID_TO("Access Valid To"),
        DESCRIPTION("Description (optional)"),
        GATE("Gate"),
    }

    enum class Answer(internal val text: Pattern) { NO(exactly("No")), YES(exactly("Yes")) }

    data class Overwrite(
        val title: String, val titleBold: Boolean, val descriptionColor: CssColor.Rgba?, val hasIcon: Boolean, val hasInput: Boolean,
    )

    // ── Tab con ───────────────────────────────────────────────────────────────

    /** 3 tab con theo thứ tự trên trang. */
    fun subTabs(): List<Pair<String, Paint>> =
        content().button(exactly(*SubTab.entries.map { it.en }.toTypedArray())).all().map { it.innerText().trim() to paintOf(it) }

    fun openSubTab(tab: SubTab) = subTab(tab).click()

    // ── Form ──────────────────────────────────────────────────────────────────

    fun waitForForm(timeoutMs: Number): Boolean = appears(control(Field.USER_ID), timeoutMs)

    fun hasTitle(): Boolean = title().isVisible

    /** Nhãn các ô của form theo thứ tự trên trang. */
    fun labels(): List<String> = form().locator("label:visible").allInnerTexts().map(String::trim)

    fun box(field: Field): BoundingBox? = shownBox(control(field))

    fun formBox(): BoundingBox? = shownBox(form())

    fun placeholder(field: Field): String? = control(field).getAttribute("placeholder")

    fun value(field: Field): String = shownValue(control(field))

    /** Các lựa chọn có giá trị, bỏ dòng gợi ý. */
    fun options(field: Field): List<String> = (control(field).locator("option").evaluateAll(
        "options => options.filter(o => o.value !== '').map(o => o.textContent.trim())",
    ) as List<*>).map(Any?::toString)

    fun choose(field: Field, label: String) {
        control(field).selectOption(SelectOption().setLabel(label))
    }

    /** false khi dropdown không có dòng gợi ý để bỏ chọn. */
    fun clearChoice(field: Field): Boolean {
        val hint = control(field).locator("option[value='']")
        if (hint.count() == 0) return false
        // Dòng gợi ý có thể bị khóa trong danh sách nên đổi giá trị ngay trên ô như khi chưa chọn.
        control(field).evaluate(
            """select => {
                Object.getOwnPropertyDescriptor(HTMLSelectElement.prototype, 'value').set.call(select, '');
                select.dispatchEvent(new Event('change', { bubbles: true }));
            }""",
        )
        return true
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

    // ── Hộp hỏi ghi đè ────────────────────────────────────────────────────────

    /** [description] là câu mô tả cần đọc màu; null khi dev chưa cung cấp. */
    fun overwrite(description: String?): Overwrite {
        val heading = dialog().getByRole(AriaRole.HEADING).first()
        val sentence = description?.let { dialog().getByText(it, Locator.GetByTextOptions().setExact(true)).first() }
        return Overwrite(
            heading.innerText().trim(), (heading.evaluate("e => Number(getComputedStyle(e).fontWeight)") as Number).toInt() >= 600,
            sentence?.takeIf { it.isVisible }?.let { colorOf(it, "color") },
            dialog().locator("svg:visible").count() > 0, dialog().locator("input:visible, textarea:visible").count() > 0,
        )
    }

    fun answer(answer: Answer): ControlState? = stateOf(answerButton(answer))

    fun press(answer: Answer) = press(answerButton(answer))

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

    private fun dialog(): Locator = page.locator("[role=alertdialog]:visible, [role=dialog]:visible").first()

    private fun answerButton(answer: Answer): Locator = dialog().button(answer.text)

    companion object {
        const val TITLE = "PERSON INFORMATION"
        const val USER_ID_HINT = "Leave blank to auto-generate an ID"

        /** Dropdown đầu tiên không phải Role Type. */
        internal fun gateSelect(scope: Locator): Locator =
            scope.locator("select:visible").filter(Locator.FilterOptions().setHasNotText("Visitor")).first()
    }
}
