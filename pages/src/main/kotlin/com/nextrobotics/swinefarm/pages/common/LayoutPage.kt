package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.util.regex.Pattern

/** Vùng nội dung bên phải sidebar, dưới header: tiêu đề trang, ô số liệu, nút, hộp thoại. */
class LayoutPage(tab: Page? = null) : BasePage(tab) {

    data class Card(val background: CssColor.Rgba, val borderColor: CssColor.Rgba, val borderWidthPx: Double)

    // ── Vùng nội dung ─────────────────────────────────────────────────────────

    fun contentBox(): BoundingBox? = boxOf(content())

    /** Màu nền nhìn thấy của vùng nội dung. */
    fun contentBackground(): CssColor.Rgba = effectiveBackground(content())

    /** Cuộn vùng nội dung (và cửa sổ) xuống cuối trang. */
    fun scrollContentToBottom() {
        content().evaluate(
            """m => { for (let n = m; n; n = n.parentElement) { n.scrollTop = n.scrollHeight; }
                      window.scrollTo(0, document.documentElement.scrollHeight); }""",
        )
    }

    /** Chờ tiêu đề trang (heading đầu tiên trong vùng nội dung) hiện; false khi hết giờ. */
    fun waitForHeading(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(heading(), timeoutMs)

    fun headingText(): String? = heading().takeIf { it.count() > 0 && it.isVisible }?.innerText()?.trim()

    /** true khi chữ [text] hiển thị trong vùng nội dung. */
    fun contentHasText(text: String): Boolean =
        content().getByText(text, Locator.GetByTextOptions().setExact(true)).first().let { it.count() > 0 && it.isVisible }

    /** true khi chữ [text] nằm trong header. */
    fun headerHasText(text: String): Boolean =
        page.locator("header").getByText(text, Locator.GetByTextOptions().setExact(true)).count() > 0

    fun titleColor(): CssColor.Rgba = colorOf(heading(), "color")

    /** Màu phụ đề: khối chữ ngay sau tiêu đề trang. */
    fun subtitleColor(): CssColor.Rgba? = subtitle()?.let { colorOf(it, "color") }

    /** Vùng nội dung không có chữ nào. */
    fun isBlank(): Boolean = content().innerText().isBlank()

    /** Trang hiện thông báo không tìm thấy (404). */
    fun showsNotFound(): Boolean = NOT_FOUND.matcher(page.locator("body").innerText()).find()

    /** Trang hiện thông báo không có quyền. */
    fun showsNoPermission(): Boolean = NO_PERMISSION.matcher(content().innerText()).find()

    /** Ô số liệu đầu tiên (thẻ nền có viền) trong vùng nội dung; null khi không thấy. */
    fun firstStatCard(): Card? {
        val card = statCard() ?: return null
        val width = (card.evaluate("e => parseFloat(getComputedStyle(e).borderTopWidth) || 0") as Number).toDouble()
        return Card(colorOf(card, "background-color"), colorOf(card, "border-top-color"), width)
    }

    /** Số phần tử hiển thị tràn ra ngoài mép phải màn hình (chữ, khối bị cắt). */
    fun elementsOverflowingRight(): List<String> {
        @Suppress("UNCHECKED_CAST")
        return page.evaluate(
            """() => { ${DomProbe.VISIBLE_FN}
                 const w = window.innerWidth;
                 return [...document.body.querySelectorAll('*')].filter(e => {
                   if (!vis(e)) return false;
                   const r = e.getBoundingClientRect();
                   if (r.right <= w + 1 || r.left >= w) return false;
                   for (let n = e.parentElement; n; n = n.parentElement) {
                     const o = getComputedStyle(n).overflowX; if (o === 'auto' || o === 'scroll' || o === 'hidden') return false;
                   }
                   return true;
                 }).slice(0, 10).map(e => e.tagName + ':' + (e.innerText || '').trim().slice(0, 40));
               }""",
        ) as List<String>
    }

    // ── Nút, hộp thoại trong vùng nội dung ────────────────────────────────────

    fun isButtonVisible(name: String): Boolean = button(name).let { it.count() > 0 && it.isVisible }

    fun isButtonEnabled(name: String): Boolean = button(name).isEnabled

    /** opacity đã tính của nút [name]. */
    fun buttonOpacity(name: String): Double =
        (button(name).evaluate("e => parseFloat(getComputedStyle(e).opacity)") as Number).toDouble()

    fun buttonBackground(name: String): CssColor.Rgba = colorOf(button(name), "background-color")

    fun buttonTextColor(name: String): CssColor.Rgba = colorOf(button(name), "color")

    fun buttonBorderColor(name: String): CssColor.Rgba = colorOf(button(name), "border-top-color")

    /** Rê chuột lên nút (kể cả nút không bấm được). */
    fun hoverButton(name: String) {
        button(name).hover(Locator.HoverOptions().setForce(true))
    }

    /** Bấm nút bỏ qua kiểm tra trạng thái (dùng để thử bấm nút không bấm được). */
    fun forceClickButton(name: String) {
        button(name).click(Locator.ClickOptions().setForce(true))
    }

    /** Có hộp thoại (dialog) đang mở. */
    fun isDialogOpen(): Boolean = dialog().let { it.count() > 0 && it.isVisible }

    /** Chờ hộp thoại mở trong [timeoutMs]. */
    fun waitForDialog(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(dialog(), timeoutMs)

    /** Bấm vào tiêu đề trang (vùng bên ngoài hộp nổi). */
    fun clickHeading() {
        heading().click()
    }

    // ── Locator (giả định theo TC, kiểm lại khi chạy lần đầu) ─────────────────

    /** Vùng nội dung: thẻ `main`. */
    private fun content(): Locator = page.locator("main").first()

    private fun heading(): Locator = content().getByRole(AriaRole.HEADING).first()

    /** Phụ đề: khối chữ kế tiếp tiêu đề trang. */
    private fun subtitle(): Locator? =
        DomProbe.mark(
            heading(),
            """h => { let n = h.nextElementSibling; while (n && !(n.innerText || '').trim()) n = n.nextElementSibling;
                      if (n) return n;
                      const p = h.parentElement; return p ? [...p.querySelectorAll('p')].find(x => x !== h && (x.innerText || '').trim()) || null : null; }""",
        )

    /** Ô số liệu: khối có màu nền, có viền, bo góc, chứa số, rộng chưa tới nửa vùng nội dung. */
    private fun statCard(): Locator? =
        DomProbe.mark(
            content(),
            """root => { const mw = root.getBoundingClientRect().width;
                 return [...root.querySelectorAll('div')].find(e => {
                   if (!vis(e)) return false;
                   const s = getComputedStyle(e); const r = e.getBoundingClientRect();
                   const bg = s.backgroundColor; const filled = bg && bg !== 'transparent' && !/rgba\(.*,\s*0\)$/.test(bg);
                   return filled && parseFloat(s.borderTopWidth) >= 1 && r.width < mw / 2 && /\d/.test(e.innerText || '');
                 }) || null; }""",
        )

    private fun button(name: String): Locator =
        content().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(name).setExact(true)).first()

    private fun dialog(): Locator =
        page.getByRole(AriaRole.DIALOG).or(page.getByRole(AriaRole.ALERTDIALOG)).first()

    companion object {
        private val NOT_FOUND: Pattern = Pattern.compile("\\b404\\b|page not found|không tìm thấy trang", Pattern.CASE_INSENSITIVE)
        private val NO_PERMISSION: Pattern = Pattern.compile(
            "access denied|permission denied|forbidden|not authorized|không có quyền|từ chối truy cập",
            Pattern.CASE_INSENSITIVE,
        )
    }
}
