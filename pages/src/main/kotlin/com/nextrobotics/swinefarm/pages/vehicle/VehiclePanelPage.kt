package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TextMatch
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64
import java.util.regex.Pattern

/** Màu của nhãn, khung hoặc nút. */
data class Paint(val background: CssColor.Rgba, val color: CssColor.Rgba, val border: CssColor.Rgba)

data class ControlState(val text: String, val enabled: Boolean, val dimmed: Boolean, val hasIcon: Boolean, val paint: Paint)

/** [native] là thông báo của trình duyệt trên ô đang được chọn, còn lại là chữ đỏ web vẽ dưới ô. */
data class FieldError(val text: String, val native: Boolean)

/** Phần chung của các khối trong trang Vehicle Access Control. Locator dựa trên nhãn của TC, chưa đối chiếu với DOM thật. */
abstract class VehiclePanelPage(tab: Page?) : BasePage(tab) {

    fun pressEscape() = page.keyboard().press("Escape")

    protected fun content(): Locator =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setLevel(1)).first().locator("xpath=../../..")

    /** Thẻ bo góc gần nhất chứa [title]. */
    protected fun panel(title: Pattern): Locator =
        content().getByText(title).filter(visible()).first().locator("xpath=ancestor::*[contains(@class,'rounded')][1]")

    /** Phần tử `div` nhỏ nhất trong [scope] thỏa mọi [conditions]. */
    protected fun innermost(scope: Locator, vararg conditions: Locator.FilterOptions): Locator =
        conditions.fold(scope.locator("div:visible, li:visible, label:visible, tr:visible")) { found, condition -> found.filter(condition) }.last()

    protected fun visible(): Locator.FilterOptions = Locator.FilterOptions().setVisible(true)

    protected fun having(selector: String): Locator.FilterOptions = Locator.FilterOptions().setHas(page.locator(selector))

    protected fun havingText(text: String): Locator.FilterOptions = Locator.FilterOptions().setHasText(word(text))

    protected fun Locator.button(name: Pattern): Locator =
        getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(name)).filter(visible())

    protected fun paintOf(locator: Locator): Paint =
        Paint(colorOf(locator, "background-color"), colorOf(locator, "color"), colorOf(locator, "border-top-color"))

    /** null khi nút không hiện. */
    protected fun stateOf(button: Locator): ControlState? {
        if (!button.first().isVisible) return null
        val control = button.first()
        val paint = paintOf(control)
        val faded = (control.evaluate("e => Number(getComputedStyle(e).opacity)") as Number).toDouble() < 1
        val muted = DISABLED_BACKGROUNDS.any(paint.background::matches) || DISABLED_COLORS.any(paint.color::matches)
        return ControlState(
            control.innerText().trim(), control.isEnabled && control.getAttribute("aria-disabled") != "true",
            faded || muted, control.locator("svg").first().isVisible, paint,
        )
    }

    /** Bấm bằng chuột kể cả khi nút đang khóa. */
    protected fun press(button: Locator) = button.first().click(Locator.ClickOptions().setForce(true))

    /** Dòng ngay sau [label] trong [scope]; null khi không có nhãn. */
    protected fun valueAfter(scope: Locator, label: String): String? {
        val lines = scope.visibleLines()
        val index = lines.indexOfFirst { it.trimEnd(':', ' ').equals(label, ignoreCase = true) }
        return if (index < 0) null else lines.getOrNull(index + 1)
    }

    protected fun errorOf(control: Locator): FieldError? {
        val alone = control.locator("xpath=ancestor::*[count(.//input|.//select|.//textarea)=1][last()]")
        val shown = alone.locator("p:visible, span:visible, small:visible, div:visible").all()
            .firstOrNull { it.innerText().trim().length > 1 && it.locator("*").count() == 0 && colorOf(it, "color").isRed }
        if (shown != null) return FieldError(shown.innerText().trim(), native = false)
        val message = control.evaluate("e => document.activeElement === e ? e.validationMessage : ''") as String
        return message.takeIf { it.isNotEmpty() }?.let { FieldError(it, native = true) }
    }

    /** Gõ như người dùng: ô số của trình duyệt tự bỏ ký tự không nhận. */
    protected fun typeInto(control: Locator, value: String) {
        control.click()
        control.press("Control+A")
        control.press("Delete")
        control.pressSequentially(value)
    }

    /** Nhập ngày `dd/mm/yyyy`; ô ngày của trình duyệt nhận giá trị ISO. */
    protected fun typeDate(control: Locator, value: String) {
        if (control.getAttribute("type") == "date") {
            control.fill(if (value.isEmpty()) "" else value.split('/').reversed().joinToString("-"))
        } else {
            typeInto(control, value)
        }
    }

    protected fun chooseFile(input: Locator, file: Path) = input.setInputFiles(file)

    protected fun dropFile(target: Locator, file: Path, mimeType: String) {
        target.evaluate(
            """(zone, [name, type, data]) => {
                const bytes = Uint8Array.from(atob(data), c => c.charCodeAt(0));
                const transfer = new DataTransfer();
                transfer.items.add(new File([bytes], name, { type }));
                for (const event of ['dragenter', 'dragover', 'drop'])
                    zone.dispatchEvent(new DragEvent(event, { bubbles: true, cancelable: true, dataTransfer: transfer }));
            }""",
            listOf(file.fileName.toString(), mimeType, Base64.getEncoder().encodeToString(Files.readAllBytes(file))),
        )
    }

    /** Các phần tử có chữ bị cắt hoặc tràn khỏi khung chứa trong [scope]. */
    protected fun clippedTexts(scope: Locator): List<String> =
        (scope.evaluate(
            """root => [...root.querySelectorAll('h1,h2,h3,p,span,button,label,th')].filter(e => {
                if (!e.innerText?.trim() || !e.getClientRects().length) return false;
                const style = getComputedStyle(e);
                return style.display !== 'inline' && e.scrollWidth > e.clientWidth + 1;
            }).map(e => e.innerText.trim())""",
        ) as List<*>).map(Any?::toString)

    companion object {
        private val DISABLED_BACKGROUNDS = listOf("#8EC5FF", "#F3F4F6", "#D1D5DC")
        private val DISABLED_COLORS = listOf("#99A1AF", "#D1D5DC")

        /** Khớp đúng một trong các [texts], không phân biệt hoa thường. */
        internal fun exactly(vararg texts: String): Pattern =
            Pattern.compile(texts.joinToString("|", "^\\s*(", ")\\s*$") { TextMatch.escape(it) }, Pattern.CASE_INSENSITIVE)

        /** Nhãn ô nhập, có thể kèm dấu `*`. */
        internal fun label(vararg texts: String): Pattern =
            Pattern.compile(texts.joinToString("|", "^\\s*(", ")\\s*\\*?\\s*$") { TextMatch.escape(it) }, Pattern.CASE_INSENSITIVE)

        /** `CAM-1` không khớp `CAM-10`. */
        internal fun word(text: String): Pattern = Pattern.compile("(^|[^\\w-])${TextMatch.escape(text)}($|[^\\w-])")
    }
}
