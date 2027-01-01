package com.nextrobotics.swinefarm.pages.user

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor

/** Hộp thêm, sửa, xem người dùng. Vị trí hộp và lớp phủ đọc bằng `ConfirmDialogPage`. */
class UserFormPage(tab: Page? = null) : BasePage(tab) {

    enum class Field { NAME, EMAIL, GROUP, PASSWORD }

    data class GroupOption(val text: String, val checked: Boolean)
    data class FieldStyle(val background: CssColor.Rgba, val border: CssColor.Rgba)

    fun isOpen(): Boolean = dialog().isVisible

    fun title(): String = dialog().getByRole(AriaRole.HEADING).innerText().trim()

    fun text(): String = dialog().innerText()

    fun hasCloseButton(): Boolean = closeButton().isVisible

    fun close() = closeButton().click()

    // ── Ô nhập ────────────────────────────────────────────────────────────────

    fun fieldCount(): Int = labels().count()

    fun label(field: Field): String = labels().nth(field.ordinal).innerText().trim()

    fun box(field: Field): BoundingBox? = boxOf(control(field))

    fun value(field: Field): String = control(field).let {
        if (field == Field.GROUP) it.innerText().trim() else it.inputValue()
    }

    fun fill(field: Field, value: String) =
        if (field == Field.PASSWORD) fillPassword(value) else control(field).fill(value)

    /** Lỗi của Playwright được thay bằng thông báo không kèm giá trị: log thao tác `fill` có thể chứa mật khẩu. */
    private fun fillPassword(value: String) =
        try {
            control(Field.PASSWORD).fill(value)
        } catch (_: PlaywrightException) {
            throw IllegalStateException("Không điền được ô mật khẩu của hộp người dùng")
        }

    /** Dòng gợi ý hoặc lỗi dưới ô; rỗng khi không có. */
    fun note(field: Field): String = noteLocator(field).takeIf { it.isVisible }?.innerText()?.trim().orEmpty()

    fun noteColor(field: Field): CssColor.Rgba = colorOf(noteLocator(field), "color")

    fun style(field: Field): FieldStyle = control(field).let {
        FieldStyle(colorOf(it, "background-color"), colorOf(it, "border-top-color"))
    }

    fun passwordType(): String? = control(Field.PASSWORD).getAttribute("type")

    fun passwordLength(): Int = value(Field.PASSWORD).length

    fun passwordInputCount(): Int = dialog().locator("input[type=password]").count()

    /** Nút nằm cạnh ô mật khẩu (nút hiện mật khẩu). */
    fun hasPasswordReveal(): Boolean = fieldBlock(Field.PASSWORD).locator("button, svg").first().isVisible

    /** Nút xóa, công tắc hoặc lựa chọn khóa tài khoản trong hộp; rỗng khi không có. */
    fun removalControls(): List<String> = RemovalControls.within(dialog())

    fun inputCount(): Int = dialog().locator("input:visible, textarea:visible, select:visible").count()

    // ── Ô nhóm quyền ──────────────────────────────────────────────────────────

    fun openGroups(): List<GroupOption> {
        control(Field.GROUP).click()
        appears(options().first())
        return options().all().map {
            GroupOption(it.innerText().trim(), it.locator("svg.lucide-check").isVisible)
        }
    }

    fun chooseGroup(name: String) {
        options().filter(Locator.FilterOptions().setHasText(name)).first().click()
        waitUntil { !options().first().isVisible }
    }

    fun closeGroups() {
        control(Field.GROUP).press("Escape")
        waitUntil { !options().first().isVisible }
    }

    // ── Chân hộp ──────────────────────────────────────────────────────────────

    fun footerTexts(): List<String> = footerButtons().allInnerTexts().map(String::trim)

    fun submitBackground(): CssColor.Rgba = colorOf(footerButtons().last(), "background-color")

    fun submit() = footerButtons().last().click()

    fun cancel() = dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Cancel").setExact(true)).click()

    /** Bấm vào [shownText] trong hộp xem rồi gõ [typed]. */
    fun typeOver(shownText: String, typed: String) {
        dialog().getByText(shownText, Locator.GetByTextOptions().setExact(true)).first().click()
        page.keyboard().type(typed)
    }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun dialog(): Locator = page.locator("[role=dialog][aria-modal=true]:visible").first()

    private fun closeButton(): Locator = dialog().locator("button:has(svg.lucide-x)")

    private fun labels(): Locator = dialog().locator("label:visible")

    private fun fieldBlock(field: Field): Locator = labels().nth(field.ordinal).locator("xpath=..")

    private fun control(field: Field): Locator =
        fieldBlock(field).locator(if (field == Field.GROUP) "button[aria-haspopup=listbox]" else "input")

    private fun noteLocator(field: Field): Locator = fieldBlock(field).locator("> p").first()

    private fun options(): Locator = page.locator("[role=listbox] [role=option]:visible")

    private fun footerButtons(): Locator = dialog().locator("xpath=./div[last()]").getByRole(AriaRole.BUTTON)
}
