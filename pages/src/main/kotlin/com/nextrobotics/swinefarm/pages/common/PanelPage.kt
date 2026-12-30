package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.TimeoutError
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.core.utils.TextMatch
import java.net.URLDecoder
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64
import java.util.regex.Pattern

/** Màu của nhãn, khung hoặc nút. */
data class Paint(val background: CssColor.Rgba, val color: CssColor.Rgba, val border: CssColor.Rgba)

data class ControlState(val text: String, val enabled: Boolean, val dimmed: Boolean, val hasIcon: Boolean, val paint: Paint)

/** [native] là thông báo của trình duyệt trên ô đang được chọn, còn lại là chữ đỏ web vẽ dưới ô. */
data class FieldError(val text: String, val native: Boolean)

/** Khung có chữ, màu và icon. */
data class Frame(val lines: List<String>, val paint: Paint, val hasIcon: Boolean)

/** Chip bước hướng dẫn. */
data class Chip(val text: String, val paint: Paint)

/** Số dòng đang hiện và tổng số dòng ghi ở chân bảng. */
data class RowCount(val shown: Int, val total: Int)

data class CellStyle(val color: CssColor.Rgba, val monospace: Boolean)

data class HeaderStyle(val background: CssColor.Rgba, val color: CssColor.Rgba)

/** Request web đã gửi, kèm tham số và mã trả về. */
data class SentRequest(val query: Map<String, String>, val status: Int)

/** Phần chung của các khối trong trang kiểm soát ra/vào. Locator dựa trên nhãn của TC, chưa đối chiếu với DOM thật. */
abstract class PanelPage(tab: Page?) : BasePage(tab) {

    /** 4 nút chuyển trang, nhận theo icon hoặc chữ. */
    enum class PageMove(internal val icon: String, internal val text: Pattern) {
        FIRST("chevrons-left", exactly("First")),
        PREVIOUS("chevron-left", exactly("Previous", "Prev")),
        NEXT("chevron-right", exactly("Next")),
        LAST("chevrons-right", exactly("Last")),
    }

    fun pageButton(move: PageMove): ControlState? = stateOf(pageMoveButton(move))

    fun turnPage(move: PageMove) = pageMoveButton(move).first().click()

    private fun pageMoveButton(move: PageMove): Locator = content().locator("button:visible")
        .filter(having("svg.lucide-${move.icon}")).or(content().button(move.text))

    protected fun content(): Locator =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setLevel(1)).first().locator("xpath=../../..")

    /** Như [boxOf] nhưng trả null ngay khi phần tử chưa có trên trang, thay vì chờ hết hạn rồi báo lỗi. */
    protected fun shownBox(locator: Locator): BoundingBox? = if (locator.isVisible) boxOf(locator) else null

    /** Thẻ bo góc gần nhất chứa [title]. */
    protected fun panel(title: Pattern): Locator =
        content().getByText(title).filter(visible()).first().locator("xpath=ancestor::*[contains(@class,'rounded')][1]")

    /** Phần tử `div` nhỏ nhất trong [scope] thỏa mọi [conditions]. */
    protected fun innermost(scope: Locator, vararg conditions: Locator.FilterOptions): Locator =
        conditions.fold(scope.locator("div:visible, li:visible, label:visible, tr:visible")) { found, condition -> found.filter(condition) }.last()

    protected fun visible(): Locator.FilterOptions = Locator.FilterOptions().setVisible(true)

    protected fun having(selector: String): Locator.FilterOptions = Locator.FilterOptions().setHas(page.locator(selector))

    /** Có phần tử ghi [text]. Tìm theo từng phần tử vì chữ của cả khối bị nối liền, ví dụ tên "Cổng 1" rồi tới mã "CAM-1" thành "Cổng 1CAM-1". */
    protected fun havingText(text: String): Locator.FilterOptions = Locator.FilterOptions().setHas(page.getByText(word(text)))

    protected fun withoutText(text: Pattern): Locator.FilterOptions = Locator.FilterOptions().setHasNot(page.getByText(text))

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

    protected fun frame(locator: Locator): Frame = Frame(locator.visibleLines(), paintOf(locator), locator.locator("svg").first().isVisible)

    // ── Đọc bằng một lệnh, không chờ phần tử hiện ─────────────────────────────
    // Đọc nhiều lệnh trong `waitUntil` thì phần tử mất giữa chừng làm cả lần chờ trả false, nên điều kiện chờ dùng các hàm này, `isVisible` hoặc `count`.

    /** Chữ của phần tử đầu tiên đang hiện; null khi không có. */
    protected fun textOf(locator: Locator): String? = locator.filter(visible()).first().allInnerTexts().firstOrNull()?.trim()

    /** Các dòng chữ của phần tử đầu tiên đang hiện; rỗng khi không có. */
    protected fun linesOf(locator: Locator): List<String> = splitLines(textOf(locator).orEmpty())

    protected fun splitLines(text: String): List<String> = text.lines().map(String::trim).filter(String::isNotEmpty)

    /** Nút đang hiện và bấm được. */
    protected fun isReady(button: Locator): Boolean =
        button.first().and(page.locator(":not(:disabled):not([aria-disabled='true'])")).isVisible

    /** Ô [control] đang báo lỗi, hiểu như [errorOf]. */
    protected fun hasError(control: Locator): Boolean =
        CssColor.texts(notesUnder(control).filter(Locator.FilterOptions().setHasNot(page.locator("*")))).any { (text, color) -> text.length > 1 && color.isRed } ||
            control.evaluateAll("es => es.some(e => document.activeElement === e && !!e.validationMessage)") == true

    fun chips(texts: List<String>): List<Chip> = texts.mapNotNull { text ->
        val chip = chip(text)
        val shape = chip.locator("xpath=ancestor-or-self::*[contains(@class,'border')][1]")
        chip.takeIf { it.isVisible }?.let { Chip(it.innerText().trim(), paintOf(shape)) }
    }

    /** Vị trí từng chip, để kiểm thứ tự trên trang. */
    fun chipBoxes(texts: List<String>): List<BoundingBox?> = texts.map { shownBox(chip(it)) }

    /** Số dấu "›" hoặc icon mũi tên nối các chip, đếm trong khối nhỏ nhất chứa cả chip đầu và chip cuối. */
    fun chipSeparators(texts: List<String>): Int {
        val row = chip(texts.first()).locator("xpath=ancestor::*[contains(., \"${texts.last()}\")][1]")
        return row.getByText(exactly("›")).filter(visible()).count().let { if (it > 0) it else row.locator("svg.lucide-chevron-right:visible").count() }
    }

    fun pressChip(text: String) = press(chip(text))

    protected fun chip(text: String): Locator =
        content().locator("span:visible, div:visible, li:visible").getByText(text, Locator.GetByTextOptions().setExact(true)).first()

    /** Chạy [action] rồi đọc response của request tới [path] gửi ngay sau đó; null khi web không gửi request này. */
    protected fun sentRequest(path: String, action: () -> Unit): SentRequest? {
        val request = try {
            page.waitForRequest(
                { NetworkRecorder.pathOf(it.url()) == path }, Page.WaitForRequestOptions().setTimeout(REQUEST_WINDOW), action,
            )
        } catch (_: TimeoutError) {
            return null
        }
        val response = request.response() ?: return null
        val query = request.url().substringAfter('?', "").split('&').filter { '=' in it }
            .associate { it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), Charsets.UTF_8) }
        return SentRequest(query, response.status())
    }

    /** Bấm bằng chuột kể cả khi nút đang khóa. */
    protected fun press(button: Locator) = button.first().click(Locator.ClickOptions().setForce(true))

    // ── Bảng ──────────────────────────────────────────────────────────────────

    /** Chân bảng dạng "… 50 of 1,234 …"; null khi chưa hiện. */
    protected fun countIn(footer: Locator): RowCount? {
        val text = footer.takeIf { it.isVisible }?.innerText() ?: return null
        val (shown, total) = COUNT_NUMBERS.find(text)?.destructured ?: return null
        return RowCount(shown.replace(",", "").toInt(), total.replace(",", "").toInt())
    }

    protected fun cellStyle(text: Locator): CellStyle? = text.takeIf { it.isVisible }?.let { CellStyle(colorOf(it, "color"), isMonospace(it)) }

    protected fun isMonospace(text: Locator): Boolean = text.evaluate("e => /mono/i.test(getComputedStyle(e).fontFamily)") == true

    /** Nhãn bo góc, viền 1 px. */
    protected fun isOutlined(label: Locator): Boolean = label.evaluate(
        "e => { const s = getComputedStyle(e); return parseFloat(s.borderTopWidth) === 1 && parseFloat(s.borderTopLeftRadius) > 0; }",
    ) == true

    protected fun hasSearchIcon(search: Locator): Boolean = search.locator("xpath=..").locator("svg.lucide-search").first().isVisible

    /** [field] rộng hơn từng phần tử trong [others]; false khi thiếu phần tử. */
    protected fun isWidest(field: Locator, vararg others: Locator): Boolean {
        val width = shownBox(field)?.width ?: return false
        return others.all { (shownBox(it)?.width ?: return false) < width }
    }

    /** Dòng ngay sau [label] trong [scope]; null khi không có nhãn. */
    protected fun valueAfter(scope: Locator, label: String): String? = valueAfter(scope.visibleLines(), label)

    protected fun valueAfter(lines: List<String>, label: String): String? {
        val index = lines.indexOfFirst { it.trimEnd(':', ' ').equals(label, ignoreCase = true) }
        return if (index < 0) null else lines.getOrNull(index + 1)
    }

    /** Ô nhập có nhãn [label] trong [scope]. */
    protected fun fieldControl(scope: Locator, label: Pattern): Locator = scope.locator("label:visible")
        .filter(Locator.FilterOptions().setHasText(label)).first()
        .locator("xpath=ancestor-or-self::*[.//input or .//select or .//textarea][1]").locator("input, select, textarea").first()

    /** Chữ đang hiện trong ô; ô chọn trả tên lựa chọn. */
    protected fun shownValue(control: Locator): String =
        if (control.evaluate("e => e.tagName === 'SELECT'") == true) control.locator("option:checked").innerText().trim()
        else control.inputValue()

    protected fun optionTexts(control: Locator): List<String> = control.locator("option").allTextContents().map(String::trim)

    protected fun errorOf(control: Locator): FieldError? {
        val shown = notesUnder(control).all()
            .firstOrNull { it.innerText().trim().length > 1 && it.locator("*").count() == 0 && colorOf(it, "color").isRed }
        if (shown != null) return FieldError(shown.innerText().trim(), native = false)
        val message = control.evaluate("e => document.activeElement === e ? e.validationMessage : ''") as String
        return message.takeIf { it.isNotEmpty() }?.let { FieldError(it, native = true) }
    }

    /** Chữ quanh ô [control], trong khối lớn nhất chỉ có ô đó. */
    private fun notesUnder(control: Locator): Locator = control.locator("xpath=ancestor::*[count(.//input|.//select|.//textarea)=1][last()]")
        .locator("p:visible, span:visible, small:visible, div:visible")

    /** Lỗi Playwright khi điền mang theo giá trị đã điền như biển số, tên người, nên thay bằng câu chỉ nêu [what]. */
    protected fun withoutValue(what: String, fill: () -> Unit) {
        try {
            fill()
        } catch (_: PlaywrightException) {
            throw IllegalStateException("Không điền được $what")
        }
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
        private val COUNT_NUMBERS = Regex("""([\d,]+)\s+of\s+([\d,]+)""")
        private const val REQUEST_WINDOW = 1_000.0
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
