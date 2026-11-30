package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.util.regex.Pattern

/** Chuông ở góc phải header, ô số chưa đọc và hộp danh sách sự kiện vi phạm. */
class BellPanel(tab: Page? = null) : BasePage(tab) {

    /** 1 dòng trong hộp chuông. */
    data class Row(
        val text: String,
        val title: String,
        val subLine: String?,
        val date: String?,
        val time: String?,
        val dotColor: CssColor.Rgba?,
        /** Tiêu đề nằm trên 1 dòng. */
        val titleSingleLine: Boolean,
        /** Tiêu đề bị cắt và kết thúc bằng "…" (chữ "…" thật hoặc `text-overflow: ellipsis` đang cắt). */
        val titleEllipsized: Boolean,
        /** Tiêu đề không tràn khỏi hộp và không đè lên cột ngày giờ. */
        val titleInsideBounds: Boolean,
    )

    /** Kết quả lăn chuột trong danh sách của hộp. */
    data class ScrollResult(
        val listScrollTopBefore: Double,
        val listScrollTopAfter: Double,
        val titleYBefore: Double?,
        val titleYAfter: Double?,
        val viewAllYBefore: Double?,
        val viewAllYAfter: Double?,
        val windowScrollYBefore: Double,
        val windowScrollYAfter: Double,
    )

    // ── Chuông, ô số ──────────────────────────────────────────────────────────

    fun isBellVisible(): Boolean = bellButton().isVisible

    fun bellBox(): BoundingBox? = boxOf(bellButton())

    /** Màu icon chuông (thuộc tính `color` của svg). */
    fun bellIconColor(): CssColor.Rgba = colorOf(bellButton().locator("svg").first(), "color")

    /** Chữ trong ô số đỏ; null khi không có ô số hiển thị. */
    fun badgeText(): String? {
        val b = badge()
        return if (b.count() > 0 && b.isVisible) b.innerText().trim() else null
    }

    /** Số chưa đọc trên chuông; 0 khi không có ô số. */
    fun badgeCount(): Int = badgeText()?.removeSuffix("+")?.toIntOrNull() ?: 0

    /** Chờ ô số hiện đúng [expected] (null: không có ô số); false khi hết giờ. */
    fun waitForBadge(expected: String?, timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean =
        waitUntil(timeoutMs) { badgeText() == expected }

    /** Chờ ô số hiện với số từ [min] trở lên; trả số cuối cùng đọc được. */
    fun waitForBadgeAtLeast(min: Int, timeoutMs: Number = EnvConfig.defaultTimeoutMs): Int {
        waitUntil(timeoutMs) { badgeCount() >= min }
        return badgeCount()
    }

    fun badgeBox(): BoundingBox? = badge().takeIf { it.count() > 0 && it.isVisible }?.let { boxOf(it) }

    fun badgeBackground(): CssColor.Rgba = colorOf(badge(), "background-color")

    fun badgeTextColor(): CssColor.Rgba = colorOf(badge(), "color")

    /** Ô số dạng tròn: bán kính bo từ nửa cạnh ngắn trở lên. */
    fun isBadgeRound(): Boolean =
        badge().evaluate(
            "e => { const r = e.getBoundingClientRect(); return (parseFloat(getComputedStyle(e).borderTopLeftRadius) || 0) >= Math.min(r.width, r.height) / 2 - 0.5; }",
        ) as Boolean

    /** Số nằm gọn trong ô (chữ không tràn khỏi ô). */
    fun isBadgeTextInside(): Boolean =
        badge().evaluate("e => e.scrollWidth <= e.clientWidth + 1 && e.scrollHeight <= e.clientHeight + 1") as Boolean

    /**
     * Chữ của các khối có màu nền đang hiển thị trong vùng chuông (ô số, ô đỏ rỗng).
     * Danh sách rỗng nghĩa là chuông chỉ còn icon.
     */
    fun visibleBadgeShapes(): List<String> {
        @Suppress("UNCHECKED_CAST")
        return bellButton().evaluate(
            """b => { ${DomProbe.VISIBLE_FN}
                 const scope = b.parentElement || b;
                 return [...scope.querySelectorAll('*')].filter(x => {
                   if (!vis(x) || x.tagName === 'svg' || x.closest('svg')) return false;
                   if (x === b) return false;
                   const bg = getComputedStyle(x).backgroundColor;
                   const filled = bg && bg !== 'transparent' && !/rgba\(.*,\s*0\)$/.test(bg);
                   const digits = /^\d+\+?$/.test((x.innerText || '').trim());
                   return (filled && x.getBoundingClientRect().width <= 32) || digits;
                 }).map(x => (x.innerText || '').trim());
               }""",
        ) as List<String>
    }

    // ── Hộp danh sách ─────────────────────────────────────────────────────────

    /** Bấm chuông (mở hoặc đóng hộp). */
    fun click() {
        bellButton().click()
    }

    /** Mở hộp; trả true khi hộp hiện trong [timeoutMs]. */
    fun open(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean {
        if (!isOpen()) click()
        return appears(panelTitle(), timeoutMs)
    }

    fun isOpen(): Boolean = panelTitle().let { it.count() > 0 && it.isVisible }

    /** Chờ hộp đóng; false khi hết giờ. */
    fun waitClosed(timeoutMs: Number = 3_000): Boolean = waitUntil(timeoutMs) { !isOpen() }

    fun title(): String? = panelTitle().takeIf { it.count() > 0 }?.innerText()?.trim()

    /** Số tổng ở góc phải đầu hộp; null khi không thấy. */
    fun totalCount(): Int? {
        val text = panelTitle().evaluate(
            """t => { for (let c = t.parentElement, i = 0; c && i < 3; c = c.parentElement, i++) {
                        const w = document.createTreeWalker(c, NodeFilter.SHOW_TEXT);
                        for (let n = w.nextNode(); n; n = w.nextNode()) { const s = n.textContent.trim(); if (/^\d+\+?$/.test(s)) return s; }
                      } return null; }""",
        ) as String?
        return text?.removeSuffix("+")?.toIntOrNull()
    }

    fun panelBox(): BoundingBox? = panel()?.let { boxOf(it) }

    fun titleBox(): BoundingBox? = boxOf(panelTitle())

    fun viewAllText(): String? = viewAllButton().takeIf { it.count() > 0 }?.innerText()?.trim()

    fun viewAllColor(): CssColor.Rgba = colorOf(viewAllButton(), "color")

    fun viewAllBox(): BoundingBox? = viewAllButton().takeIf { it.count() > 0 && it.isVisible }?.let { boxOf(it) }

    /** true khi nút xem tất cả hiển thị và nằm trọn trong màn hình. */
    fun isViewAllInViewport(): Boolean {
        val b = viewAllBox() ?: return false
        val (w, h) = viewportSize()
        return b.x >= 0 && b.y >= 0 && b.x + b.width <= w + 1 && b.y + b.height <= h + 1
    }

    fun viewAll() {
        viewAllButton().click()
    }

    /** Các dòng trong hộp theo thứ tự hiển thị (trên xuống). */
    fun rows(): List<Row> {
        val p = panel() ?: return emptyList()
        @Suppress("UNCHECKED_CAST")
        val raw = p.evaluate(ROWS_JS) as List<Map<String, Any?>>
        return raw.mapIndexed { i, m ->
            val dot = if (m["dot"] == true) p.locator("[data-sf-row-dot='$i']").first() else null
            Row(
                text = m["text"].toString(),
                title = m["title"].toString(),
                subLine = m["sub"]?.toString(),
                date = m["date"]?.toString(),
                time = m["time"]?.toString(),
                dotColor = dot?.let { colorOf(it, "background-color") },
                titleSingleLine = m["single"] == true,
                titleEllipsized = m["ellipsis"] == true,
                titleInsideBounds = m["inside"] == true,
            )
        }
    }

    /** Dòng đầu tiên chứa [text]; null khi không có. */
    fun row(text: String): Row? = rows().firstOrNull { it.text.contains(text) }

    /** Chờ dòng chứa [text] hiện ở vị trí [index] (0 = trên cùng); false khi hết giờ. */
    fun waitForRowAt(text: String, index: Int, timeoutMs: Number): Boolean =
        waitUntil(timeoutMs) { rows().getOrNull(index)?.text?.contains(text) == true }

    fun clickRow(text: String) {
        val p = panel() ?: error("Hộp chuông chưa mở")
        p.getByText(text).first().click()
    }

    /** Khối có thanh cuộn dọc trong hộp: `overflow-y` là auto/scroll. */
    fun hasScrollableList(): Boolean = scrollList() != null

    /** Lăn chuột [deltaY] px trên danh sách và đo vị trí trước, sau. */
    fun wheelInList(deltaY: Double): ScrollResult {
        val list = scrollList() ?: error("Không thấy danh sách cuộn trong hộp chuông")
        fun top() = (list.evaluate("e => e.scrollTop") as Number).toDouble()
        fun winY() = (page.evaluate("() => window.scrollY") as Number).toDouble()
        val before = Triple(top(), titleBox()?.y, viewAllBox()?.y)
        val winBefore = winY()
        list.hover()
        page.mouse().wheel(0.0, deltaY)
        waitUntil(1_000) { top() != before.first }
        return ScrollResult(before.first, top(), before.second, titleBox()?.y, before.third, viewAllBox()?.y, winBefore, winY())
    }

    // ── Locator (giả định theo TC, kiểm lại khi chạy lần đầu) ─────────────────

    /** Chuông: nút cuối trong header. */
    private fun bellButton(): Locator {
        val named = page.locator("header").getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(BELL_NAME))
        return if (named.count() > 0) named.first() else page.locator("header").first().getByRole(AriaRole.BUTTON).last()
    }

    /** Ô số: phần tử trong nút chuông chỉ chứa số. */
    private fun badge(): Locator =
        bellButton().locator("span, div").filter(Locator.FilterOptions().setHasText(BADGE_TEXT)).last()

    private fun panelTitle(): Locator = page.getByText(TITLE, Page.GetByTextOptions().setExact(true)).first()

    private fun viewAllButton(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(VIEW_ALL))
            .or(page.getByRole(AriaRole.LINK, Page.GetByRoleOptions().setName(VIEW_ALL))).first()

    /** Khung hộp: khối nhỏ nhất chứa cả tiêu đề và nút xem tất cả. */
    private fun panel(): Locator? {
        if (!isOpen()) return null
        val box = page.locator("div").filter(Locator.FilterOptions().setHas(panelTitle()))
            .filter(Locator.FilterOptions().setHas(viewAllButton()))
        return if (box.count() > 0) box.last() else null
    }

    private fun scrollList(): Locator? {
        val p = panel() ?: return null
        return DomProbe.mark(
            p,
            """root => [...root.querySelectorAll('*')].find(e => {
                 const s = getComputedStyle(e).overflowY; return (s === 'auto' || s === 'scroll') && vis(e);
               }) || null""",
        )
    }

    companion object {
        const val TITLE_EN = "Event Violations"
        const val TITLE_VI = "Sự kiện vi phạm"
        const val VIEW_ALL_EN = "View All Events"
        const val VIEW_ALL_VI = "Xem tất cả sự kiện"
        const val BADGE_RED = "#FB2C36"
        const val BELL_GRAY = "#4A5565"

        private val TITLE: Pattern = Pattern.compile("^(${Pattern.quote(TITLE_EN)}|${Pattern.quote(TITLE_VI)})$")
        private val VIEW_ALL: Pattern = Pattern.compile("^(${Pattern.quote(VIEW_ALL_EN)}|${Pattern.quote(VIEW_ALL_VI)})$")
        private val BELL_NAME: Pattern = Pattern.compile("notification|thông báo|bell|chuông", Pattern.CASE_INSENSITIVE)
        private val BADGE_TEXT: Pattern = Pattern.compile("^\\s*\\d+\\+?\\s*$")

        /**
         * Dòng = khối ngoài cùng trong hộp có đúng 1 ngày dd/mm/yyyy. Tiêu đề là dòng chữ đầu tiên,
         * dòng phụ là dòng có " · ", chấm màu là khối nhỏ bo tròn có màu nền, không có chữ.
         */
        private val ROWS_JS = """
            panel => {
              panel.querySelectorAll('[data-sf-row-dot]').forEach(e => e.removeAttribute('data-sf-row-dot'));
              const re =/\d{2}\/\d{2}\/\d{4}/g;
              const cnt = e => ((e.innerText || '').match(re) || []).length;
              const rows = [...panel.querySelectorAll('*')].filter(e => cnt(e) === 1 && (e.parentElement === panel || cnt(e.parentElement) !== 1));
              const filled = bg => bg && bg !== 'transparent' && !/rgba\(.*,\s*0\)$/.test(bg);
              return rows.map((r, i) => {
                const lines = (r.innerText || '').split('\n').map(s => s.trim()).filter(Boolean);
                const date = lines.find(s => /^\d{2}\/\d{2}\/\d{4}$/.test(s)) || null;
                const time = lines.find(s => /^\d{1,2}:\d{2}(:\d{2})?$/.test(s)) || null;
                const sub = lines.find(s => s.includes(' · ')) || null;
                const title = lines[0] || '';
                let titleEl = null;
                const w = document.createTreeWalker(r, NodeFilter.SHOW_TEXT);
                for (let t = w.nextNode(); t; t = w.nextNode()) { if (t.textContent.trim() && title.startsWith(t.textContent.trim().slice(0, 10))) { titleEl = t.parentElement; break; } }
                let single = false, ellipsis = false, inside = false;
                if (titleEl) {
                  const s = getComputedStyle(titleEl); const tr = titleEl.getBoundingClientRect();
                  const lh = parseFloat(s.lineHeight) || parseFloat(s.fontSize) * 1.5;
                  single = tr.height <= lh * 1.5;
                  ellipsis = titleEl.textContent.trim().endsWith('…') || (s.textOverflow === 'ellipsis' && titleEl.scrollWidth > titleEl.clientWidth);
                  const pr = panel.getBoundingClientRect();
                  let dateLeft = Infinity;
                  const w2 = document.createTreeWalker(r, NodeFilter.SHOW_TEXT);
                  for (let t = w2.nextNode(); t; t = w2.nextNode()) {
                    if (/\d{2}\/\d{2}\/\d{4}/.test(t.textContent)) { dateLeft = t.parentElement.getBoundingClientRect().left; break; }
                  }
                  inside = tr.right <= pr.right + 1 && tr.right <= dateLeft + 1;
                }
                const dot = [...r.querySelectorAll('*')].find(x => {
                  const b = x.getBoundingClientRect(); const s = getComputedStyle(x);
                  return !(x.innerText || '').trim() && b.width > 0 && b.width <= 16 && b.height <= 16 && filled(s.backgroundColor) &&
                         (parseFloat(s.borderTopLeftRadius) || 0) >= Math.min(b.width, b.height) * 0.4;
                });
                if (dot) dot.setAttribute('data-sf-row-dot', String(i));
                return { text: r.innerText || '', title, sub, date, time, dot: !!dot, single, ellipsis, inside };
              });
            }
        """.trimIndent()
    }
}
