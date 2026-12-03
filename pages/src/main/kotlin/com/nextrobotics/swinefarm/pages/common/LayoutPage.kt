package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.nio.file.Path
import java.util.regex.Pattern

/**
 * Header (thanh chứa chuông) và vùng nội dung chung của mọi trang sau đăng nhập.
 *
 * Web không dùng thẻ `header`, `main`: header là phần tử cha gần nhất của nút chuông rộng từ nửa
 * viewport và cao từ 48 px; vùng nội dung là khối ngoài cùng chứa tiêu đề trang nhưng không chứa
 * navigation và chuông.
 */
class LayoutPage(tab: Page? = null) : BasePage(tab) {

    data class Border(val widthPx: Double, val color: CssColor.Rgba)

    /** Phần tử hiển thị trong header: tên các nút, chữ, số ô nhập, ảnh (không tính svg), tiêu đề. */
    data class HeaderContent(
        val buttonNames: List<String>,
        val text: String,
        val inputCount: Int,
        val imageCount: Int,
        val headingCount: Int,
    )

    // ── Header ────────────────────────────────────────────────────────────────

    fun headerBox(): BoundingBox? = header()?.let { boxOf(it) }

    fun headerBackground(): CssColor.Rgba? = header()?.let { colorOf(it, "background-color") }

    fun headerBorderBottom(): Border? = header()?.let {
        Border((it.evaluate("e => parseFloat(getComputedStyle(e).borderBottomWidth) || 0") as Number).toDouble(), colorOf(it, "border-bottom-color"))
    }

    fun headerContent(): HeaderContent? {
        val h = header() ?: return null
        val m = h.evaluate(
            """e => { const vis = x => { const r = x.getBoundingClientRect(); return r.width > 0 && r.height > 0; };
                 const all = sel => [...e.querySelectorAll(sel)].filter(vis);
                 return { buttons: all('button, [role=button], a[href]').map(b => b.getAttribute('aria-label') || b.getAttribute('title') || (b.innerText || '').trim()),
                          text: (e.innerText || '').trim(), inputs: all('input, textarea, [role=searchbox], [role=textbox]').length,
                          images: all('img').length, headings: all('h1, h2, h3, h4, [role=heading]').length };
               }""",
        ) as Map<*, *>
        @Suppress("UNCHECKED_CAST")
        val names = (m["buttons"] as List<Any?>).map { it.toString() }
        fun n(k: String) = (m[k] as Number).toInt()
        return HeaderContent(names, m["text"].toString(), n("inputs"), n("images"), n("headings"))
    }

    fun waitForMobileMenu(): Boolean = appears(mobileMenu())

    private fun mobileMenu(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(MOBILE_MENU))

    fun contentScrollTop(): Double = content().evaluate(
        """el => {
            for (let p = el; p && p !== document.body; p = p.parentElement) {
                if (p.scrollHeight > p.clientHeight && /auto|scroll/.test(getComputedStyle(p).overflowY)) return p.scrollTop;
            }
            return document.scrollingElement.scrollTop;
        }""",
    ).let { (it as Number).toDouble() }

    fun tapMobileMenu() {
        mobileMenu().tap()
    }

    fun hasMobileMenuBackdrop(): Boolean = page.locator("div.fixed.inset-0").evaluateAll(
        """els => els.some(e => {
            const style = getComputedStyle(e), rect = e.getBoundingClientRect();
            return rect.width >= innerWidth - 1 && rect.height >= innerHeight - 1
                && style.backgroundColor !== "rgba(0, 0, 0, 0)" && style.visibility === "visible";
        })""",
    ) == true

    fun clickBell() {
        bell().click()
    }

    fun bellBox(): BoundingBox? = boxOf(bell())

    fun isBellVisible(): Boolean = bell().isVisible

    /** Chờ chuông hiện trong header; false khi hết giờ. */
    fun waitForBell(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(bell(), timeoutMs)

    /** Nội dung số trên badge, gồm dấu + nếu UI rút gọn. */
    fun bellBadgeText(): String? =
        bell().innerText().trim().takeIf { it.matches(Regex("""\d[\d,]*\+?""")) }

    /** Chụp phần đầu viewport chứa chuông và mục AI Events. */
    fun captureUnreadIndicators(menuBox: BoundingBox, fileName: String): Path {
        val bell = bellBox()
        val bottom = maxOf(menuBox.y + menuBox.height, bell?.let { it.y + it.height } ?: 0.0)
        val (width, height) = EnvConfig.viewport
        val path = EnvConfig.reportPath(EnvConfig.screenshotDir, fileName)
        page.screenshot(
            Page.ScreenshotOptions()
                .setPath(path)
                .setClip(0.0, 0.0, width.toDouble(), (bottom + 8).coerceAtMost(height.toDouble()))
        )
        return path
    }

    // ── Vùng nội dung ─────────────────────────────────────────────────────────

    /** Chờ tiêu đề trang (heading cấp 1) hiện trong vùng nội dung; false khi hết giờ. */
    fun waitForTitle(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(title(), timeoutMs)

    /** Chờ nội dung trang mới xuất hiện sau khi URL đã đổi. */
    fun waitForTitleChange(previousTitle: String?, timeoutMs: Number): Boolean =
        waitUntil(timeoutMs) { titleText()?.let { it.isNotEmpty() && it != previousTitle } == true }

    fun titleText(): String? = title().takeIf { it.isVisible }?.innerText()?.trim()

    fun isBlankTab(): Boolean = page.url() == "about:blank" && page.locator("body").innerText().isBlank()

    fun isHeadingVisible(text: String): Boolean =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(text).setExact(true)).isVisible

    fun contentBox(): BoundingBox? = boxOf(content())

    /** Màu nền nhìn thấy của vùng nội dung. */
    fun contentBackground(): CssColor.Rgba = effectiveBackground(content())

    /** true khi vùng nội dung có chữ đúng [text] đang hiển thị. */
    fun contentHasText(text: String): Boolean =
        content().getByText(text, Locator.GetByTextOptions().setExact(true)).first().isVisible

    /** true khi header có chữ [text]. */
    fun headerHasText(text: String): Boolean = header()?.innerText()?.contains(text) == true

    /** Cuộn vùng cuộn của nội dung xuống cuối; trả số px đã cuộn. */
    fun scrollContentToBottom(): Double =
        (content().evaluate(
            """c => { const cands = [c, ...c.querySelectorAll('*')];
                 let sc = cands.find(e => { const s = getComputedStyle(e); return /(auto|scroll)/.test(s.overflowY) && e.scrollHeight > e.clientHeight + 1; });
                 for (let p = c.parentElement; !sc && p; p = p.parentElement) {
                   const s = getComputedStyle(p); if (/(auto|scroll)/.test(s.overflowY) && p.scrollHeight > p.clientHeight + 1) sc = p;
                 }
                 sc = sc || document.scrollingElement;
                 const before = sc.scrollTop; sc.scrollTop = sc.scrollHeight; return sc.scrollTop - before; }""",
        ) as Number).toDouble()

    /** true khi trang hoặc vùng nội dung có thanh cuộn ngang. */
    fun hasHorizontalOverflow(): Boolean =
        hasHorizontalScroll() || content().evaluate(
            """c => [c, ...c.querySelectorAll('*')].some(e => { const s = getComputedStyle(e);
                 return /(auto|scroll)/.test(s.overflowX) && e.scrollWidth > e.clientWidth + 1; })""",
        ) as Boolean

    /** true khi trang hiện thông báo 404 / không tìm thấy. */
    fun showsNotFound(): Boolean = NOT_FOUND.matcher(page.locator("body").innerText()).find()

    /** true khi vùng nội dung không có chữ. */
    fun isContentBlank(): Boolean = content().count() == 0 || content().innerText().isBlank()

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun bell(): Locator = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(BELL_NAME)).first()

    private fun header(): Locator? {
        if (bell().count() == 0) return null
        return DomProbe.mark(
            bell(),
            "b => { let e = b.parentElement; while (e && (e.getBoundingClientRect().width < window.innerWidth / 2 || e.getBoundingClientRect().height < 48)) e = e.parentElement; return e; }",
        )
    }

    private fun content(): Locator =
        page.locator("div").filter(Locator.FilterOptions().setHas(page.getByRole(AriaRole.HEADING)))
            .filter(Locator.FilterOptions().setHasNot(page.getByRole(AriaRole.NAVIGATION)))
            .filter(Locator.FilterOptions().setHasNot(bell())).first()

    private fun title(): Locator =
        content().getByRole(AriaRole.HEADING, Locator.GetByRoleOptions().setLevel(1)).first()

    companion object {
        private val MOBILE_MENU = Pattern.compile("^(Open menu|Mở menu)$", Pattern.CASE_INSENSITIVE)
        val BELL_NAME: Pattern = Pattern.compile("^(Event Violations|Sự kiện vi phạm)$")
        const val HEADER_BG = "#FFFFFF"
        const val HEADER_BORDER = "#E5E7EB"
        private val NOT_FOUND = Pattern.compile("\\b404\\b|page not found|không tìm thấy trang", Pattern.CASE_INSENSITIVE)
    }
}
