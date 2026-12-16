package com.nextrobotics.swinefarm.pages.common

import com.google.gson.Gson
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TextMatch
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

    data class Surface(val background: CssColor.Rgba, val border: Border)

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

    fun clickBell(touch: Boolean = false) {
        if (touch) bell().tap() else bell().click()
    }

    fun isMobileMenuVisible(): Boolean = mobileMenu().isVisible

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

    /** Mỗi document lưu cờ nếu đã vẽ chuỗi đối chiếu, kể cả trong lúc tải hoặc đổi route. */
    fun watchRenderedText(text: String) {
        val script = """(() => {
            const expected = ${Gson().toJson(text)};
            window.__swineFarmRenderedText = false;
            function sample() {
                if (window.__swineFarmRenderedText || !document.body) return;
                window.__swineFarmRenderedText = document.body.innerText.split('\n').some(line => line.trim() === expected);
            }
            new MutationObserver(sample).observe(document, {childList: true, characterData: true, subtree: true, attributes: true});
            sample();
        })()"""
        page.addInitScript(script)
        page.evaluate(script)
    }

    fun sawWatchedText(): Boolean = page.evaluate("() => window.__swineFarmRenderedText === true") == true

    fun watchContentVisibility(heading: String) {
        page.evaluate(
            """name => {
                window.__swineFarmHiddenContent = false;
                const visible = h => {
                    const rect = h.getBoundingClientRect(), style = getComputedStyle(h);
                    return rect.width > 0 && rect.height > 0 && style.visibility === 'visible' && Number(style.opacity) > 0;
                };
                const until = performance.now() + 5000;
                function sample() {
                    const headings = [...document.querySelectorAll('h1,[role=heading]')];
                    if (!headings.some(h => h.innerText.trim() === name && visible(h))) window.__swineFarmHiddenContent = true;
                    if (performance.now() < until) requestAnimationFrame(sample);
                }
                requestAnimationFrame(sample);
            }""",
            heading,
        )
    }

    fun contentDisappeared(): Boolean = page.evaluate("() => window.__swineFarmHiddenContent === true") == true

    fun hasBrokenTranslation(): Boolean {
        val region = content()
        if (!region.isVisible) return false
        val labels = region.evaluate(
            """e => [...e.querySelectorAll('h1,h2,h3,p,span,label,button,th,option,[placeholder],[aria-label]')]
                .filter(x => !x.closest('td, [role=cell], [role=gridcell]') && (x.offsetWidth > 0 || x.tagName === 'OPTION'))
                .flatMap(x => [x.innerText, x.getAttribute('placeholder'), x.getAttribute('aria-label')])
                .filter(Boolean)""",
        ) as List<*>
        return labels.filterIsInstance<String>().any(::containsBrokenText)
    }

    private fun containsBrokenText(text: String): Boolean =
        text.lineSequence().any { UNDEFINED.containsMatchIn(it) || TRANSLATION_KEY.matches(it.trim()) }

    private fun button(label: String): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(label).setExact(true))

    fun isBlankTab(): Boolean = page.url() == "about:blank" && page.locator("body").innerText().isBlank()

    fun hasButton(label: String): Boolean = button(label).isVisible

    fun sectionHasButtons(title: String, labels: List<String>): Boolean {
        val name = Pattern.compile("^" + TextMatch.escape(title) + "$", Pattern.CASE_INSENSITIVE)
        val heading = content().getByRole(AriaRole.HEADING, Locator.GetByRoleOptions().setName(name))
        val section = heading.locator("xpath=ancestor::div[count(.//h3)=1 and .//button][1]")
        return section.isVisible && labels.all { label ->
            section.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true)).isVisible
        }
    }

    fun contentHeadings(): List<String> = content().getByRole(AriaRole.HEADING).allInnerTexts().map(String::trim)

    fun visibleFiltersAreReadable(): Boolean {
        val filters = content().locator("select:visible").all()
        val inspected = filters.map { select ->
            select.click()
            try {
                val options = select.locator("option").allTextContents().map(String::trim)
                options.isNotEmpty() && options.none { it.isBlank() || containsBrokenText(it) } && !hasBrokenTranslation()
            } finally {
                select.press("Escape")
            }
        }
        return inspected.isNotEmpty() && inspected.all { it }
    }

    fun selectApplicationTab(label: String) {
        val named = button(label).or(page.getByRole(AriaRole.TAB, Page.GetByRoleOptions().setName(label).setExact(true)))
        applicationTabs().and(named).click()
    }

    /** Ưu tiên role tab, sau đó đến dải nút tab có đường kẻ cùng hàng trong ứng dụng. */
    fun inspectApplicationTabs(inspect: (String) -> Unit): Int {
        val tabs = applicationTabs().all()
        for (tab in tabs) {
            val label = tab.innerText().trim()
            tab.click()
            inspect(label)
        }
        return tabs.size
    }

    private fun applicationTabs(): Locator {
        val region = content()
        val semantic = region.getByRole(AriaRole.TAB).filter(Locator.FilterOptions().setVisible(true))
        if (semantic.count() > 0) return semantic
        return region.locator(":is(div,nav):has(> button.border-b-2 + button.border-b-2) > button.border-b-2:visible")
    }

    fun openAndCloseDialog(add: String, cancel: String): Boolean {
        button(add).click()
        val close = button(cancel).filter(Locator.FilterOptions().setVisible(true)).last()
        if (!appears(close)) return false
        val parent = close.locator("xpath=ancestor::*[.//input][1]")
        val clean = parent.isVisible && !containsBrokenText(parent.innerText())
        close.click()
        return !close.isVisible && clean
    }

    fun userIdentities(): List<Pair<String, String>> {
        val cells = content().getByRole(AriaRole.ROW).all().mapNotNull { row ->
            row.getByRole(AriaRole.CELL).first().takeIf { it.isVisible }?.innerText()
        }
        return cells.mapNotNull { cell ->
            val lines = cell.lines().map(String::trim).filter(String::isNotBlank)
            val emailIndex = lines.indexOfFirst { EMAIL.matches(it) }
            if (emailIndex <= 0) null else lines[emailIndex - 1] to lines[emailIndex]
        }
    }

    fun visibleControlTextFits(): Boolean = content().locator("button:visible, [role=tab]:visible, h1:visible, h2:visible, h3:visible")
        .evaluateAll(CONTROL_TEXT_FITS) == true

    fun viewportMatches(width: Int, height: Int): Boolean =
        page.evaluate("([w,h]) => innerWidth === w && innerHeight === h", listOf(width, height)) == true

    fun visibleHeadingFits(label: String): Boolean {
        val heading = content().getByRole(AriaRole.HEADING, Locator.GetByRoleOptions().setName(label).setExact(true))
        if (!heading.isVisible) return false
        heading.scrollIntoViewIfNeeded()
        return heading.evaluate(HEADING_ON_SCREEN) == true
    }

    fun filterAndActionLayoutFits(): Boolean =
        content().locator("button:visible, select:visible, [role=tab]:visible")
            .evaluateAll(ACTION_LAYOUT_FITS) == true

    fun dataRowCount(): Int = content().getByRole(AriaRole.ROW)
        .filter(Locator.FilterOptions().setHas(page.getByRole(AriaRole.CELL))).count()

    fun isHeadingVisible(text: String): Boolean =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(text).setExact(true)).isVisible

    fun titleColor(): CssColor.Rgba = colorOf(title(), "color")

    fun subtitleColor(): CssColor.Rgba = colorOf(title().locator("xpath=following-sibling::p[1]"), "color")

    fun clickTitle() = title().click()

    fun metricStyle(label: String): Surface? = metricCard(label)?.let {
        Surface(colorOf(it, "background-color"), Border(
            (it.evaluate("e => parseFloat(getComputedStyle(e).borderTopWidth) || 0") as Number).toDouble(),
            colorOf(it, "border-top-color"),
        ))
    }

    fun metricNumber(label: String): Int? = metricCard(label)
        ?.getByRole(AriaRole.HEADING)?.first()?.textContent()?.trim()?.replace(",", "")?.toIntOrNull()

    fun metricsFit(): Boolean = content().evaluate("""c => {
        const headings = [...c.querySelectorAll('h2')].filter(e => /^\d/.test(e.innerText.trim()));
        const boxes = headings.map(e => e.closest('div.border') || e.parentElement);
        return boxes.length > 0 && boxes.every((e, i) => {
            const r = e.getBoundingClientRect();
            return r.left >= -1 && r.right <= innerWidth + 1 && e.scrollWidth <= e.clientWidth + 1 &&
                boxes.slice(i + 1).every(other => {
                    const b = other.getBoundingClientRect();
                    return r.right <= b.left + 1 || b.right <= r.left + 1 || r.bottom <= b.top + 1 || b.bottom <= r.top + 1;
                });
        });
    }""") == true

    fun showsAccessDenied(): Boolean = ACCESS_DENIED.matcher(page.locator("body").innerText()).find()

    fun addUserVisible(): Boolean = addUser().isVisible

    fun addUserDisabled(): Boolean = addUser().isDisabled

    fun tryAddUser() = addUser().evaluate("e => e.click()")

    fun dialogVisible(): Boolean = page.getByRole(AriaRole.DIALOG).first().isVisible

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

    fun openMobileMenu() = mobileMenu().click()

    fun mobileMenuVisible(): Boolean = mobileMenu().isVisible

    fun sessionExpiredNoticeVisible(): Boolean =
        page.getByText(SESSION_EXPIRED).first().isVisible

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun mobileMenu(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(MOBILE_MENU))
            .or(page.locator("button").filter(Locator.FilterOptions().setHas(page.locator("svg.lucide-menu"))))
            .first()

    internal fun bell(): Locator = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(BELL_NAME)).first()

    private fun header(): Locator? {
        if (bell().count() == 0) return null
        return DomProbe.mark(
            bell(),
            "b => { let e = b.parentElement; while (e && (e.getBoundingClientRect().width < window.innerWidth / 2 || e.getBoundingClientRect().height < 48)) e = e.parentElement; return e; }",
        )
    }

    private fun content(): Locator {
        val sidebar = page.getByRole(AriaRole.NAVIGATION).filter(Locator.FilterOptions().setHas(
            page.getByRole(AriaRole.LINK, Page.GetByRoleOptions().setName(DASHBOARD_LINK)),
        ))
        return page.locator("div").filter(Locator.FilterOptions().setHas(page.getByRole(AriaRole.HEADING)))
            .filter(Locator.FilterOptions().setHasNot(sidebar))
            .filter(Locator.FilterOptions().setHasNot(bell())).first()
    }

    private fun title(): Locator =
        content().getByRole(AriaRole.HEADING, Locator.GetByRoleOptions().setLevel(1)).first()

    private fun addUser(): Locator =
        content().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Add User").setExact(true))

    private fun metricCard(label: String): Locator? {
        val name = content().getByText(label, Locator.GetByTextOptions().setExact(true)).first()
        if (!name.isVisible) return null
        return DomProbe.mark(name, """e => {
            for (let p = e.parentElement; p; p = p.parentElement) {
                if (p.querySelector('h2, [role=heading]') && parseFloat(getComputedStyle(p).borderTopWidth) > 0) return p;
            }
            return null;
        }""")
    }

    companion object {
        private val DASHBOARD_LINK = Pattern.compile("^(Dashboard|Bảng điều khiển)$")
        private val MOBILE_MENU = Pattern.compile(
            "^(open (menu|sidebar|navigation)|toggle (menu|sidebar|navigation)|menu|mở (menu|thanh bên))$",
            Pattern.CASE_INSENSITIVE,
        )
        private val SESSION_EXPIRED =
            Pattern.compile("session (has )?expired|phiên (đã )?hết hạn", Pattern.CASE_INSENSITIVE)
        val BELL_NAME: Pattern = Pattern.compile("^(Event Violations|Sự kiện vi phạm)$")
        const val HEADER_BG = "#FFFFFF"
        const val HEADER_BORDER = "#E5E7EB"
        private val EMAIL = Regex("""[^@\s]+@[^@\s]+\.[^@\s]+""")
        private const val HEADING_ON_SCREEN = """e => {
            const range = document.createRange(); range.selectNodeContents(e);
            const rects = [...range.getClientRects()].filter(r => r.width && r.height);
            return rects.length > 0 && rects.every(r => r.left >= -1 && r.right <= innerWidth + 1 &&
                r.top >= -1 && r.bottom <= innerHeight + 1);
        }"""
        private const val ACTION_LAYOUT_FITS = """elements => {
            const controls = elements.filter(e => !e.closest('table'));
            const box = e => e.getBoundingClientRect();
            const overlap = (a,b) => Math.min(a.right,b.right) - Math.max(a.left,b.left) > 1 &&
                Math.min(a.bottom,b.bottom) - Math.max(a.top,b.top) > 1;
            return controls.every((e,i) => {
                const r = box(e);
                if (r.width <= 0 || r.height <= 0 || r.left < -1 || r.right > innerWidth + 1) return false;
                if (e.tagName === 'SELECT' && e.selectedOptions.length > 0) {
                    const chosen = e.selectedOptions[0].label;
                    const canvas = document.createElement('canvas').getContext('2d');
                    const css = getComputedStyle(e);
                    canvas.font = css.font;
                    if (canvas.measureText(chosen).width > e.clientWidth - parseFloat(css.paddingLeft) - parseFloat(css.paddingRight) - 8) return false;
                }
                return controls.slice(i+1).every(other => e.contains(other) || other.contains(e) || !overlap(r, box(other)));
            });
        }"""
        private const val CONTROL_TEXT_FITS = """elements => elements.every(e => {
            const box = e.getBoundingClientRect();
            const r = document.createRange(); r.selectNodeContents(e);
            return [...r.getClientRects()].filter(t => t.width > 0 && t.height > 0).every(t =>
                t.left >= box.left - 1 && t.right <= box.right + 1 && t.top >= box.top - 1 && t.bottom <= box.bottom + 1);
        })"""
        private val UNDEFINED = Regex("""\bundefined\b""")
        private val TRANSLATION_KEY = Regex("""[a-z][a-zA-Z0-9_]*\.[a-zA-Z][a-zA-Z0-9_]*(?:\.[a-zA-Z0-9_]+)*""")
        private val NOT_FOUND = Pattern.compile("\\b404\\b|page not found|không tìm thấy trang", Pattern.CASE_INSENSITIVE)
        private val ACCESS_DENIED = Pattern.compile("access denied|permission denied|403 forbidden|you do not have permission", Pattern.CASE_INSENSITIVE)
    }
}
