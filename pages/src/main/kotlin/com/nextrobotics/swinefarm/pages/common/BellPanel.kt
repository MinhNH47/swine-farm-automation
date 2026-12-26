package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.util.regex.Pattern

class BellPanel(tab: Page? = null) : BasePage(tab) {
    private val layout = LayoutPage(tab)

    data class Badge(
        val box: BoundingBox?,
        val background: CssColor.Rgba,
        val color: CssColor.Rgba,
        val rounded: Boolean,
        val textFits: Boolean,
    )

    data class Row(
        val title: String,
        val subtitle: String,
        val date: String?,
        val time: String?,
        val dateAboveTime: Boolean,
    )

    fun toggle() = layout.bell().click()

    fun isOpen(): Boolean = panel().isVisible

    fun box(): BoundingBox? = boxOf(panel())

    fun iconBox(): BoundingBox? = boxOf(icon())

    fun iconColor(): CssColor.Rgba = colorOf(icon(), "color")

    fun badge(): Badge? {
        val badge = badgeElement() ?: return null
        val shape = badge.evaluate("""e => {
            const r = e.getBoundingClientRect(), s = getComputedStyle(e);
            const radii = [s.borderTopLeftRadius, s.borderTopRightRadius, s.borderBottomLeftRadius, s.borderBottomRightRadius];
            const rounded = radii.every(v => v.endsWith('%') ? parseFloat(v) >= 50 : parseFloat(v) >= r.height / 2);
            return [rounded, e.scrollWidth <= e.clientWidth && e.scrollHeight <= e.clientHeight];
        }""") as List<*>
        return Badge(boxOf(badge), colorOf(badge, "background-color"), colorOf(badge, "color"), shape[0] == true, shape[1] == true)
    }

    fun hasBadge(): Boolean = badgeElement() != null

    fun headerTitle(): String = heading().innerText().trim()

    fun total(): Int? = (heading().evaluate("""e => {
        for (let p = e.parentElement; p && p.getAttribute('role') !== 'dialog'; p = p.parentElement) {
            const text = p.innerText.replace(e.innerText, '').trim();
            if (/^\d[\d,]*$/.test(text)) return Number(text.replace(/,/g, ''));
        }
        return null;
    }""") as Number?)?.toInt()

    fun footerText(): String = footer().innerText().trim()

    fun footerColor(): CssColor.Rgba = colorOf(footer(), "color")

    fun openAllEvents() = footer().click()

    fun panelText(): String = panel().innerText()

    fun rows(): List<Row> {
        val raw = rowElements().evaluateAll("""rows => rows.map(e => {
            const [title, subtitle] = e.querySelectorAll('p');
            const text = e.innerText.replace(title?.innerText || '', '').replace(subtitle?.innerText || '', '');
            const date = text.match(/\b\d{2}\/\d{2}\/\d{4}\b/)?.[0] || null;
            const time = text.match(/\b\d{2}:\d{2}:\d{2}\b/)?.[0] || null;
            const leaves = [...e.querySelectorAll('*')].filter(n => n.childElementCount === 0);
            const d = leaves.find(n => n.textContent.trim() === date)?.getBoundingClientRect();
            const t = leaves.find(n => n.textContent.trim() === time)?.getBoundingClientRect();
            return {title: title?.innerText.trim() || '', subtitle: subtitle?.innerText.trim() || '', date, time,
                    dateAboveTime: !!d && !!t && d.bottom <= t.top + 1 && d.left >= e.getBoundingClientRect().left + e.clientWidth / 2};
        })""") as List<*>
        return raw.map { value ->
            val row = value as Map<*, *>
            Row(row["title"].toString(), row["subtitle"].toString(), row["date"] as String?, row["time"] as String?, row["dateAboveTime"] == true)
        }
    }

    fun clickRow(title: String) = row(title).click()

    fun dotColor(title: String): CssColor.Rgba? = dotColorIn(row(title))

    /** Màu chấm ở dòng của event có mã [id], dùng khi nhiều dòng trùng tiêu đề. null khi hộp chuông không có dòng này. */
    fun eventDotColor(id: String): CssColor.Rgba? =
        panel().locator("a[href='/events/$id']").first().takeIf { it.isVisible }?.let(::dotColorIn)

    private fun dotColorIn(row: Locator): CssColor.Rgba? {
        val dot = DomProbe.mark(row, """e => {
            const p = e.querySelector('p')?.getBoundingClientRect();
            return p && [...e.querySelectorAll('span, div')].find(n => {
                const r = n.getBoundingClientRect(), s = getComputedStyle(n);
                return vis(n) && !n.textContent.trim() && r.right <= p.left && r.height <= 16 &&
                    r.width <= 16 && parseFloat(s.borderTopLeftRadius) > 0;
            });
        }""")
        return dot?.let { colorOf(it, "background-color") }
    }

    fun titleIsEllipsized(title: String): Boolean = row(title).locator("p").first().evaluate("""e => {
        const s = getComputedStyle(e), r = e.getBoundingClientRect();
        const line = Number.parseFloat(s.lineHeight);
        const panel = e.closest('[role=dialog]')?.getBoundingClientRect();
        const row = e.closest('a, button, [role=listitem]');
        const time = [...(row?.querySelectorAll('*') || [])].find(n =>
            n.childElementCount === 0 && /^\d{2}\/\d{2}\/\d{4}$/.test(n.textContent.trim()))?.getBoundingClientRect();
        return e.scrollWidth > e.clientWidth && s.textOverflow === 'ellipsis' && s.whiteSpace === 'nowrap' &&
            (!Number.isFinite(line) || r.height <= line + 1) && !!panel && !!time &&
            r.right <= Math.min(panel.right, time.left) + 1;
    }""") == true

    fun scrollList(): Boolean {
        val first = rowElements().first()
        if (!first.isVisible) return false
        val list = DomProbe.mark(first, """e => {
            for (let p = e.parentElement; p && p.getAttribute('role') !== 'dialog'; p = p.parentElement) {
                if (/auto|scroll/.test(getComputedStyle(p).overflowY) && p.scrollHeight > p.clientHeight + 1) return p;
            }
            return null;
        }""") ?: return false
        val before = (list.evaluate("e => e.scrollTop") as Number).toDouble()
        list.hover()
        page.mouse().wheel(0.0, 300.0)
        return waitUntil(2_000) { (list.evaluate("e => e.scrollTop") as Number).toDouble() > before }
    }

    fun headingBox(): BoundingBox? = boxOf(heading())

    fun footerBox(): BoundingBox? = boxOf(footer())

    fun withinViewport(): Boolean = panel().evaluate("""e => {
        const r = e.getBoundingClientRect();
        return r.width > 0 && r.height > 0 && r.left >= -1 && r.top >= -1 &&
            r.right <= innerWidth + 1 && r.bottom <= innerHeight + 1;
    }""") == true

    private fun icon(): Locator = layout.bell().locator("svg").first()

    private fun badgeElement(): Locator? {
        val bell = layout.bell()
        if (!bell.isVisible) return null
        return DomProbe.mark(bell, """b => {
            return [...b.querySelectorAll('span, div')].find(e => vis(e) && (
                /^\d[\d,]*\+?$/.test(e.innerText.trim()) ||
                (getComputedStyle(e).position === 'absolute' && !e.querySelector('svg') && !e.innerText.trim())
            ));
        }""")
    }

    private fun panel(): Locator = page.getByRole(AriaRole.DIALOG)
        .filter(Locator.FilterOptions().setHas(page.getByText(LayoutPage.BELL_NAME)))

    private fun heading(): Locator = panel().getByText(LayoutPage.BELL_NAME)

    private fun footer(): Locator = panel().getByRole(AriaRole.LINK, Locator.GetByRoleOptions().setName(FOOTER))
        .or(panel().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(FOOTER)))

    private fun rowElements(): Locator = panel().locator("a, button, [role=listitem]")
        .filter(Locator.FilterOptions().setHas(page.locator("p + p")))

    private fun row(title: String): Locator = rowElements().filter(
        Locator.FilterOptions().setHas(page.getByText(title, Page.GetByTextOptions().setExact(true))),
    )

    companion object {
        const val ICON_COLOR = "#4A5565"
        const val BADGE_BACKGROUND = "#FB2C36"
        const val BADGE_COLOR = "#FFFFFF"
        const val STREAM_PATH = "/api/stream/notifications"
        const val TITLE_EN = "Event Violations"
        const val TITLE_VI = "Sự kiện vi phạm"
        const val FOOTER_EN = "View All Events"
        const val FOOTER_VI = "Xem tất cả sự kiện"
        private val FOOTER = Pattern.compile("^(?:$FOOTER_EN|$FOOTER_VI)$")
    }
}
