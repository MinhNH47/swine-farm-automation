package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

/**
 * Khảo sát cấu trúc trang để chọn locator: aria snapshot và danh sách phần tử bấm được.
 * Chỉ dùng cho test khảo sát (tag `manual`), không dùng trong test của TC.
 */
class SurveyPage(tab: Page? = null) : BasePage(tab) {

    /** 1 phần tử bấm được: thẻ, role, tên truy cập (aria-label/title), chữ, có icon, href, data-testid. */
    data class Interactive(
        val tag: String,
        val role: String?,
        val ariaLabel: String?,
        val title: String?,
        val text: String,
        val hasIcon: Boolean,
        val href: String?,
        val testId: String?,
        val parentText: String,
    )

    /** Aria snapshot của phần tử đầu tiên khớp [css]; null khi không có. */
    fun ariaSnapshot(css: String): String? {
        val l = page.locator(css).first()
        return if (l.count() > 0) l.ariaSnapshot() else null
    }

    fun bodySnapshot(): String = page.locator("body").ariaSnapshot()

    /** Số phần tử khớp [css] đang hiển thị. */
    fun visibleCount(css: String): Int =
        (page.locator(css).evaluateAll(
            "els => els.filter(e => { const r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0; }).length",
        ) as Number).toInt()

    /** Phần tử bấm được trong [css] (button, link, input, role=button…). */
    fun interactives(css: String): List<Interactive> = interactives(page.locator(css).first())

    fun interactives(root: Locator?): List<Interactive> {
        if (root == null || root.count() == 0) return emptyList()
        @Suppress("UNCHECKED_CAST")
        val raw = root.evaluate(
            """r => [...r.querySelectorAll('a, button, input, select, [role=button], [role=link], [role=switch], [role=tab], [role=menuitem]')]
                 .filter(e => { const b = e.getBoundingClientRect(); return b.width > 0 && b.height > 0; })
                 .map(e => ({
                   tag: e.tagName.toLowerCase(), role: e.getAttribute('role'),
                   aria: e.getAttribute('aria-label'), title: e.getAttribute('title'),
                   text: (e.tagName === 'INPUT' ? ('placeholder=' + (e.getAttribute('placeholder') || '')) : (e.innerText || ''))
                           .replace(/\s+/g, ' ').trim().slice(0, 60),
                   icon: !!e.querySelector('svg, img'), href: e.getAttribute('href'),
                   testId: e.getAttribute('data-testid'),
                   type: e.getAttribute('type'),
                   parent: ((e.parentElement && e.parentElement.innerText) || '').replace(/\s+/g, ' ').trim().slice(0, 80)
                 }))""",
        ) as List<Map<String, Any?>>
        return raw.map {
            Interactive(
                tag = it["tag"].toString() + (it["type"]?.let { t -> "[type=$t]" } ?: ""),
                role = it["role"] as String?,
                ariaLabel = it["aria"] as String?,
                title = it["title"] as String?,
                text = it["text"].toString(),
                hasIcon = it["icon"] == true,
                href = it["href"] as String?,
                testId = it["testId"] as String?,
                parentText = it["parent"].toString(),
            )
        }
    }

    /** Tên các khóa trong localStorage (không đọc giá trị). */
    fun localStorageKeys(): List<String> {
        @Suppress("UNCHECKED_CAST")
        return page.evaluate("() => Object.keys(window.localStorage)") as List<String>
    }

    /** Chờ khung ứng dụng (sidebar hoặc nav) hiện ra; false khi hết giờ. */
    fun waitForAppShell(timeoutMs: Number = 15_000): Boolean =
        waitUntil(timeoutMs) { visibleCount("aside, nav") > 0 }

    // ── Vùng theo role (trang không có thẻ aside/header) ──────────────────────

    private fun button(name: String): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(name).setExact(true))

    private fun has(l: Locator) = Locator.FilterOptions().setHas(l)

    /** Khối nhỏ nhất chứa cả navigation và nút "Collapse sidebar"/"Expand sidebar". */
    fun sidebar(): Locator =
        page.locator("div, aside").filter(has(page.getByRole(AriaRole.NAVIGATION)))
            .filter(has(page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(SIDEBAR_TOGGLE)))).last()

    /** Thanh ngang chứa nút chuông: phần tử cha gần nhất của nút chuông rộng từ nửa viewport. */
    fun headerBar(): Locator? =
        DomProbe.mark(bell(), "b => { let e = b.parentElement; while (e && e.getBoundingClientRect().width < window.innerWidth / 2) e = e.parentElement; return e; }")

    /** Khối nhỏ nhất chứa nút "Sign out" và dòng chữ (thẻ tài khoản). */
    fun accountCard(): Locator =
        page.locator("div").filter(has(button("Sign out"))).filter(has(page.getByRole(AriaRole.PARAGRAPH))).last()

    fun bell(): Locator = button("Event Violations")

    fun snapshotOf(l: Locator?): String? = l?.takeIf { it.count() > 0 }?.ariaSnapshot()

    /** Tag, kích thước của [l] (để biết khối là thẻ gì, rộng cao bao nhiêu). */
    fun describe(l: Locator?): String =
        l?.takeIf { it.count() > 0 }?.evaluate(
            "e => { const r = e.getBoundingClientRect(); return e.tagName.toLowerCase() + ' ' + Math.round(r.x) + ',' + Math.round(r.y) + ' ' + Math.round(r.width) + 'x' + Math.round(r.height); }",
        )?.toString() ?: "(không có)"

    /** Bấm chuông và chờ nội dung trang đổi; trả true khi trang đổi trong [timeoutMs]. */
    fun openBell(timeoutMs: Number = 5_000): Boolean {
        val before = bodySnapshot()
        bell().click()
        return waitUntil(timeoutMs) { bodySnapshot() != before }
    }

    /** Bấm nút thu gọn / mở rộng sidebar; chờ trang đổi. */
    fun toggleSidebar(timeoutMs: Number = 5_000): Boolean {
        val before = bodySnapshot()
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(SIDEBAR_TOGGLE)).first().click()
        return waitUntil(timeoutMs) { bodySnapshot() != before }
    }

    /** Vùng nội dung: khối ngoài cùng chứa tiêu đề trang nhưng không chứa navigation, chuông. */
    fun contentArea(): Locator =
        page.locator("div, main").filter(has(page.getByRole(AriaRole.HEADING)))
            .filter(Locator.FilterOptions().setHasNot(page.getByRole(AriaRole.NAVIGATION)))
            .filter(Locator.FilterOptions().setHasNot(bell())).first()

    /** Dòng dữ liệu đầu tiên của bảng (row có cell); null khi hết giờ chưa có. */
    fun firstTableRow(timeoutMs: Number = 10_000): Locator? {
        val row = page.getByRole(AriaRole.ROW).filter(has(page.getByRole(AriaRole.CELL))).first()
        return if (appears(row, timeoutMs)) row else null
    }

    /** Bấm nút hoặc link có icon đầu tiên trong dòng đầu bảng (icon xem chi tiết theo TC). */
    fun clickFirstRowLastButtonOrLink(): String {
        val row = firstTableRow() ?: return "không có dòng"
        val target = row.locator("button, a").filter(has(row.page().locator("svg"))).first()
        if (target.count() == 0) return "dòng không có nút/link icon"
        val desc = target.evaluate("e => e.outerHTML.slice(0, 160)") as String
        target.click()
        waitUntil(10_000) { currentPath() != "/events" }
        return desc
    }

    companion object {
        private val SIDEBAR_TOGGLE = java.util.regex.Pattern.compile("^(collapse|expand) sidebar$", java.util.regex.Pattern.CASE_INSENSITIVE)
    }
}
