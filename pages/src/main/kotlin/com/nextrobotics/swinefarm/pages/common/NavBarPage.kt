package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.util.regex.Pattern

/** Sidebar (`aside`) và header chung của mọi trang sau đăng nhập. */
class NavBarPage(tab: Page? = null) : BasePage(tab) {

    data class MenuItem(val name: String, val hasIcon: Boolean)

    data class AccountCard(val fullName: String?, val role: String?, val hasAvatar: Boolean, val hasLogoutIcon: Boolean)

    /** Viền 1 cạnh: bề dày (px) và màu. */
    data class Border(val widthPx: Double, val color: CssColor.Rgba)

    /** Nội dung nhìn thấy trong header. */
    data class HeaderContent(
        val buttonCount: Int,
        val text: String,
        val inputCount: Int,
        val imageCount: Int,
        val headingCount: Int,
    )

    /** Tên sản phẩm ở đầu sidebar. */
    data class ProductName(
        val lineCount: Int,
        val color: CssColor.Rgba,
        val fontWeight: Int,
        val box: BoundingBox?,
        val hasLogoLeft: Boolean,
    )

    /** Nhãn nhóm menu (ví dụ "APPLICATIONS"). */
    data class GroupLabel(val visible: Boolean, val renderedText: String, val color: CssColor.Rgba?, val box: BoundingBox?)

    /** Màu, vị trí các phần của thẻ tài khoản. */
    data class AccountCardStyle(
        val nameColor: CssColor.Rgba?,
        val roleColor: CssColor.Rgba?,
        val avatarBackground: CssColor.Rgba?,
        val avatarRound: Boolean,
        val logoutRightGapPx: Double,
        val cardBox: BoundingBox?,
    )

    // ── Menu ──────────────────────────────────────────────────────────────────

    /** Các mục menu trong sidebar theo thứ tự hiển thị (bỏ tiêu đề nhóm như "APPLICATIONS"). */
    fun menuItems(): List<MenuItem> {
        @Suppress("UNCHECKED_CAST")
        val raw = menuEntries().evaluateAll(
            """els => els.map(e => ({ name: (e.innerText || e.getAttribute('aria-label') || '').trim(),
                                     icon: !!e.querySelector('svg, img') }))""",
        ) as List<Map<String, Any?>>
        return raw.map { MenuItem(it["name"].toString(), it["icon"] == true) }.filter { it.name.isNotEmpty() }
    }

    fun menuNames(): List<String> = menuItems().map { it.name }

    /** Mục menu (LINK hoặc BUTTON) có tên đúng [name]. */
    fun menuItem(name: String): Locator {
        val exact = Locator.GetByRoleOptions().setName(name).setExact(true)
        return sidebar().getByRole(AriaRole.LINK, exact).or(sidebar().getByRole(AriaRole.BUTTON, exact)).first()
    }

    fun clickMenu(name: String) {
        menuItem(name).click()
    }

    /** Màu nền của mục [name]; mục đang chọn là `#155DFC`. */
    fun menuBackground(name: String): CssColor.Rgba = colorOf(menuItem(name), "background-color")

    /** Màu chữ của mục [name]; mục đang chọn là trắng. */
    fun menuTextColor(name: String): CssColor.Rgba = colorOf(menuItem(name), "color")

    /** Các mục đang có nền xanh `#155DFC` (mục đang mở). */
    fun activeMenuNames(): List<String> = menuNames().filter { menuBackground(it).matches(ACTIVE_BG) }

    // ── Thu gọn sidebar ───────────────────────────────────────────────────────

    fun collapse() {
        collapseButton().click()
    }

    /** Bấm lại nút thu gọn để mở rộng (nút dùng chung 1 vị trí). */
    fun expand() {
        collapseButton().click()
    }

    fun sidebarWidth(): Double? = boxOf(sidebar())?.width

    /** true khi sidebar chỉ còn thanh icon (bề rộng nhỏ hơn [maxWidthPx]). */
    fun isCollapsed(maxWidthPx: Double = COLLAPSED_MAX_WIDTH): Boolean = (sidebarWidth() ?: 0.0) < maxWidthPx

    /** true khi sidebar hiển thị và nằm trong viewport (trên mobile mặc định ẩn). */
    fun isSidebarShown(): Boolean {
        val s = sidebar()
        if (s.count() == 0 || !s.isVisible) return false
        val box = boxOf(s) ?: return false
        return box.x + box.width > 1 && box.width > 1
    }

    // ── Header ────────────────────────────────────────────────────────────────

    fun headerHeight(): Double? = boxOf(header())?.height

    /** Nút ≡ mở sidebar trên mobile. */
    fun openMobileMenu() {
        menuToggle().click()
    }

    // ── Ngôn ngữ ──────────────────────────────────────────────────────────────

    /** Nút đổi ngôn ngữ có tên kết thúc bằng [code] (`EN` / `VI`). */
    fun languageButton(code: String): Locator =
        sidebar().getByRole(
            AriaRole.BUTTON,
            Locator.GetByRoleOptions().setName(Pattern.compile("(^|\\s)${Pattern.quote(code)}$", Pattern.CASE_INSENSITIVE)),
        ).first()

    fun switchLanguage(code: String) {
        languageButton(code).click()
    }

    fun languageButtonBackground(code: String): CssColor.Rgba = colorOf(languageButton(code), "background-color")

    fun languageButtonTextColor(code: String): CssColor.Rgba = colorOf(languageButton(code), "color")

    // ── Tài khoản ─────────────────────────────────────────────────────────────

    /** Thẻ tài khoản ở đáy sidebar: dòng 1 họ tên, dòng 2 nhóm quyền. */
    fun accountCard(): AccountCard {
        @Suppress("UNCHECKED_CAST")
        val m = logoutButton().evaluate(
            """b => {
                 let c = b.parentElement;
                 while (c && c.parentElement && c.innerText.split('\n').filter(s => s.trim()).length < 2) c = c.parentElement;
                 const lines = (c ? c.innerText : '').split('\n').map(s => s.trim()).filter(Boolean);
                 const avatar = !!c && [...c.querySelectorAll('svg, img')].some(x => !b.contains(x));
                 return { lines, avatar, icon: !!b.querySelector('svg, img') };
               }""",
        ) as Map<String, Any?>
        val lines = (m["lines"] as? List<*>)?.map { it.toString() }.orEmpty()
        return AccountCard(lines.getOrNull(0), lines.getOrNull(1), m["avatar"] == true, m["icon"] == true)
    }

    fun logout() {
        logoutButton().click()
    }

    // ── Bố cục sidebar, header ────────────────────────────────────────────────

    fun sidebarBox(): BoundingBox? = boxOf(sidebar())

    fun sidebarBackground(): CssColor.Rgba = colorOf(sidebar(), "background-color")

    /** Chữ đang hiển thị trong sidebar (`innerText`). */
    fun sidebarText(): String = sidebar().innerText()

    fun headerBox(): BoundingBox? = boxOf(header())

    fun headerBackground(): CssColor.Rgba = colorOf(header(), "background-color")

    fun headerBorderBottom(): Border =
        Border(
            (header().evaluate("e => parseFloat(getComputedStyle(e).borderBottomWidth) || 0") as Number).toDouble(),
            colorOf(header(), "border-bottom-color"),
        )

    /** Nút, chữ, ô nhập, ảnh, tiêu đề đang hiển thị trong header. */
    fun headerContent(): HeaderContent {
        val m = header().evaluate(
            """e => { ${DomProbe.VISIBLE_FN}
                 const count = sel => [...e.querySelectorAll(sel)].filter(vis).length;
                 return { buttons: count('button, [role=button], a[href]'), text: (e.innerText || '').trim(),
                          inputs: count('input, [role=searchbox], [role=textbox]'), images: count('img'),
                          headings: count('h1, h2, h3, [role=heading]') };
               }""",
        ) as Map<*, *>
        fun n(k: String) = (m[k] as Number).toInt()
        return HeaderContent(n("buttons"), m["text"].toString(), n("inputs"), n("images"), n("headings"))
    }

    fun isHeaderVisible(): Boolean = header().isVisible

    // ── Đầu sidebar ───────────────────────────────────────────────────────────

    /** Tên sản phẩm "CP Swine Farm System"; null khi không thấy. */
    fun productName(): ProductName? {
        val container = productNameElement() ?: return null
        val m = container.evaluate(
            """(e, root) => {
                 const rg = document.createRange(); rg.selectNodeContents(e);
                 const tops = new Set([...rg.getClientRects()].filter(r => r.width > 0).map(r => Math.round(r.top)));
                 const walker = document.createTreeWalker(e, NodeFilter.SHOW_TEXT);
                 let leaf = e; for (let t = walker.nextNode(); t; t = walker.nextNode()) { if (t.textContent.trim()) { leaf = t.parentElement; break; } }
                 const nr = e.getBoundingClientRect();
                 const logo = [...root.querySelectorAll('svg, img')].some(x => {
                   const r = x.getBoundingClientRect();
                   return r.width > 0 && r.right <= nr.left + 2 && r.bottom > nr.top && r.top < nr.bottom && !x.closest('button');
                 });
                 return { lines: tops.size, weight: parseInt(getComputedStyle(leaf).fontWeight, 10) || 400, logo };
               }""",
            sidebar().elementHandle(),
        ) as Map<*, *>
        val leaf = DomProbe.mark(
            container,
            """e => { const w = document.createTreeWalker(e, NodeFilter.SHOW_TEXT);
                      for (let t = w.nextNode(); t; t = w.nextNode()) { if (t.textContent.trim()) return t.parentElement; } return e; }""",
        ) ?: container
        return ProductName(
            lineCount = (m["lines"] as Number).toInt(),
            color = colorOf(leaf, "color"),
            fontWeight = (m["weight"] as Number).toInt(),
            box = boxOf(container),
            hasLogoLeft = m["logo"] == true,
        )
    }

    fun collapseButtonBox(): BoundingBox? = boxOf(collapseButton())

    /** Vị trí y (px) các đường kẻ ngang trong sidebar (thẻ `hr` hoặc viền trên/dưới của khối rộng). */
    fun sidebarDividerYs(): List<Double> {
        @Suppress("UNCHECKED_CAST")
        val ys = sidebar().evaluate(
            """root => { ${DomProbe.VISIBLE_FN}
                 const sw = root.getBoundingClientRect().width; const out = [];
                 for (const el of [root, ...root.querySelectorAll('*')]) {
                   if (!vis(el)) continue;
                   const r = el.getBoundingClientRect(); if (r.width < sw * 0.4) continue;
                   const s = getComputedStyle(el);
                   if (el.tagName === 'HR') out.push(r.top);
                   if (parseFloat(s.borderTopWidth) >= 1 && s.borderTopStyle !== 'none') out.push(r.top);
                   if (parseFloat(s.borderBottomWidth) >= 1 && s.borderBottomStyle !== 'none') out.push(r.bottom);
                 }
                 return out;
               }""",
        ) as List<Number>
        return ys.map { it.toDouble() }.distinct().sorted()
    }

    // ── Mục menu theo vị trí (dùng khi sidebar thu gọn, mục không còn chữ) ─────

    /** Số mục menu đang hiển thị (kể cả khi chỉ còn icon). */
    fun menuEntryCount(): Int =
        (menuEntries().evaluateAll("els => { ${DomProbe.VISIBLE_FN} return els.filter(vis).length; }") as Number).toInt()

    /** Số mục menu đang hiển thị có icon. */
    fun menuIconCount(): Int =
        (menuEntries().evaluateAll(
            "els => { ${DomProbe.VISIBLE_FN} return els.filter(e => vis(e) && !!e.querySelector('svg, img')).length; }",
        ) as Number).toInt()

    fun menuEntryBackground(index: Int): CssColor.Rgba = colorOf(menuEntries().nth(index), "background-color")

    fun clickMenuEntry(index: Int) {
        menuEntries().nth(index).click()
    }

    fun menuEntryHasBadge(index: Int): Boolean = hasBadge(menuEntries().nth(index))

    // ── Mục menu theo tên ─────────────────────────────────────────────────────

    fun menuItemBox(name: String): BoundingBox? = boxOf(menuItem(name))

    /** Màu icon (thuộc tính `color` của svg) trong mục [name]. */
    fun menuIconColor(name: String): CssColor.Rgba = colorOf(menuItem(name).locator("svg, img").first(), "color")

    /** Bán kính bo 4 góc (px) của mục [name], theo thứ tự trên trái, trên phải, dưới phải, dưới trái. */
    fun menuBorderRadii(name: String): List<Double> {
        @Suppress("UNCHECKED_CAST")
        val r = menuItem(name).evaluate(
            """e => { const s = getComputedStyle(e);
                      return [s.borderTopLeftRadius, s.borderTopRightRadius, s.borderBottomRightRadius, s.borderBottomLeftRadius]
                        .map(v => parseFloat(v) || 0); }""",
        ) as List<Number>
        return r.map { it.toDouble() }
    }

    /** font-weight của chữ trong mục [name]. */
    fun menuFontWeight(name: String): Int =
        (menuItem(name).evaluate(
            """e => { const w = document.createTreeWalker(e, NodeFilter.SHOW_TEXT); let leaf = e;
                      for (let t = w.nextNode(); t; t = w.nextNode()) { if (t.textContent.trim()) { leaf = t.parentElement; break; } }
                      return parseInt(getComputedStyle(leaf).fontWeight, 10) || 400; }""",
        ) as Number).toInt()

    /** true khi cạnh mục [name] có ô số, chấm màu hay nhãn số. */
    fun menuItemHasBadge(name: String): Boolean = hasBadge(menuItem(name))

    /** Tên các mục có chữ bị cắt, xuống dòng hoặc tràn khỏi sidebar. */
    fun menuItemsClipped(): List<String> {
        @Suppress("UNCHECKED_CAST")
        return menuEntries().evaluateAll(
            """(els) => { ${DomProbe.VISIBLE_FN}
                 const aside = els.length ? els[0].closest('aside') : null;
                 const sr = aside ? aside.getBoundingClientRect() : null;
                 return els.filter(vis).filter(e => {
                   const r = e.getBoundingClientRect();
                   if (sr && r.right > sr.right + 1) return true;
                   const w = document.createTreeWalker(e, NodeFilter.SHOW_TEXT);
                   for (let t = w.nextNode(); t; t = w.nextNode()) {
                     if (!t.textContent.trim()) continue;
                     const p = t.parentElement;
                     if (p.scrollWidth > p.clientWidth + 1 && getComputedStyle(p).overflow !== 'visible') return true;
                     const rg = document.createRange(); rg.selectNodeContents(t);
                     const tops = new Set([...rg.getClientRects()].filter(x => x.width > 0).map(x => Math.round(x.top)));
                     if (tops.size > 1) return true;
                   }
                   return false;
                 }).map(e => (e.innerText || '').trim());
               }""",
        ) as List<String>
    }

    /** Tên các mục bị mờ (opacity < 1), `aria-disabled` hoặc không nhận click. */
    fun menuItemsDimmed(): List<String> {
        @Suppress("UNCHECKED_CAST")
        return menuEntries().evaluateAll(
            """els => els.filter(e => {
                 let o = 1; for (let n = e; n; n = n.parentElement) o *= parseFloat(getComputedStyle(n).opacity);
                 return o < 0.99 || e.getAttribute('aria-disabled') === 'true' || getComputedStyle(e).pointerEvents === 'none';
               }).map(e => (e.innerText || '').trim())""",
        ) as List<String>
    }

    /** Nhãn nhóm [text] (ví dụ "APPLICATIONS", "ỨNG DỤNG"). */
    fun groupLabel(text: String): GroupLabel {
        val label = sidebar().getByText(text, Locator.GetByTextOptions().setExact(true)).first()
        if (label.count() == 0 || !label.isVisible) return GroupLabel(false, "", null, null)
        return GroupLabel(true, label.innerText().trim(), colorOf(label, "color"), boxOf(label))
    }

    // ── Mobile ────────────────────────────────────────────────────────────────

    fun isMenuToggleVisible(): Boolean = menuToggle().isVisible

    /** Chờ sidebar ẩn (ra khỏi màn hình hoặc không hiển thị); false khi hết giờ. */
    fun waitSidebarHidden(timeoutMs: Number = 3_000): Boolean = waitUntil(timeoutMs) { !isSidebarShown() }

    /** Chờ sidebar hiện; false khi hết giờ. */
    fun waitSidebarShown(timeoutMs: Number = 3_000): Boolean = waitUntil(timeoutMs) { isSidebarShown() }

    /** Cuộn trong sidebar tới thẻ tài khoản; trả true khi icon đăng xuất nằm trọn trong màn hình. */
    fun scrollToAccountCard(): Boolean {
        logoutButton().scrollIntoViewIfNeeded()
        val box = boxOf(logoutButton()) ?: return false
        val (w, h) = viewportSize()
        return box.x >= 0 && box.y >= 0 && box.x + box.width <= w + 1 && box.y + box.height <= h + 1
    }

    // ── Ngôn ngữ, tài khoản (bổ sung) ─────────────────────────────────────────

    fun languageButtonBox(code: String): BoundingBox? = boxOf(languageButton(code))

    fun isLanguageButtonVisible(code: String): Boolean = languageButton(code).let { it.count() > 0 && it.isVisible }

    fun isLogoutVisible(): Boolean = logoutButton().isVisible

    /** Màu chữ 2 dòng, avatar và vị trí icon đăng xuất của thẻ tài khoản. */
    fun accountCardStyle(): AccountCardStyle {
        val card = DomProbe.mark(
            logoutButton(),
            """b => { let c = b.parentElement;
                      while (c && c.parentElement && c.innerText.split('\n').filter(s => s.trim()).length < 2) c = c.parentElement;
                      return c; }""",
        ) ?: return AccountCardStyle(null, null, null, false, Double.NaN, null)
        val lineEl = { i: Int ->
            DomProbe.mark(
                card,
                """c => { const lines = c.innerText.split('\n').map(s => s.trim()).filter(Boolean); const want = lines[$i];
                          if (!want) return null;
                          const w = document.createTreeWalker(c, NodeFilter.SHOW_TEXT);
                          for (let t = w.nextNode(); t; t = w.nextNode()) { if (t.textContent.trim() === want) return t.parentElement; }
                          return null; }""",
            )
        }
        val avatar = DomProbe.mark(
            card,
            """c => { const icon = [...c.querySelectorAll('svg, img')].find(x => !x.closest('button'));
                      if (!icon) return null;
                      for (let n = icon; n && n !== c.parentElement; n = n.parentElement) {
                        const s = getComputedStyle(n); const a = s.backgroundColor;
                        if (a && a !== 'transparent' && !/rgba\(.*,\s*0\)$/.test(a)) return n;
                      }
                      return icon; }""",
        )
        val round = avatar?.evaluate(
            "e => { const r = e.getBoundingClientRect(); return (parseFloat(getComputedStyle(e).borderTopLeftRadius) || 0) >= Math.min(r.width, r.height) * 0.45; }",
        ) == true
        val cardBox = boxOf(card)
        val btnBox = boxOf(logoutButton())
        val gap = if (cardBox != null && btnBox != null) (cardBox.x + cardBox.width) - (btnBox.x + btnBox.width) else Double.NaN
        return AccountCardStyle(
            nameColor = lineEl(0)?.let { colorOf(it, "color") },
            roleColor = lineEl(1)?.let { colorOf(it, "color") },
            avatarBackground = avatar?.let { colorOf(it, "background-color") },
            avatarRound = round,
            logoutRightGapPx = gap,
            cardBox = cardBox,
        )
    }

    // ── Locator (giả định theo TC, kiểm lại khi chạy lần đầu) ─────────────────

    /** Phần tử nhỏ nhất trong sidebar có chữ "CP Swine Farm System" (tên có thể tách 2 dòng). */
    private fun productNameElement(): Locator? =
        DomProbe.mark(
            sidebar(),
            """root => { const norm = s => (s || '').replace(/\s+/g, ' ').trim();
                         const all = [...root.querySelectorAll('*')].filter(e => vis(e) && norm(e.innerText) === '$PRODUCT_NAME');
                         return all.length ? all[all.length - 1] : null; }""",
        )

    /** Ô số hoặc chấm màu trong [scope]: phần tử con chỉ có số, hoặc khối nhỏ bo tròn có màu nền. */
    private fun hasBadge(scope: Locator): Boolean =
        scope.evaluate(
            """e => { ${DomProbe.VISIBLE_FN}
                 return [...e.querySelectorAll('*')].some(x => {
                   if (!vis(x)) return false;
                   if (/^\d+\+?$/.test((x.innerText || '').trim()) && x.children.length === 0) return true;
                   const r = x.getBoundingClientRect(); const s = getComputedStyle(x);
                   const bg = s.backgroundColor; const filled = bg && bg !== 'transparent' && !/rgba\(.*,\s*0\)$/.test(bg);
                   return x.tagName !== 'svg' && filled && r.width <= 20 && r.height <= 20 &&
                          (parseFloat(s.borderTopLeftRadius) || 0) >= Math.min(r.width, r.height) * 0.4;
                 });
               }""",
        ) as Boolean

    private fun sidebar(): Locator = page.locator("aside").first()

    private fun header(): Locator = page.locator("header").first()

    /** Mục menu: link hoặc nút có chữ trong sidebar, trừ nút ngôn ngữ, thu gọn, đăng xuất. */
    private fun menuEntries(): Locator =
        sidebar().locator("nav a[href], nav [role=link], nav button").let { nav ->
            if (nav.count() > 0) nav else sidebar().locator("a[href], [role=link]")
        }

    private fun collapseButton(): Locator {
        val named = sidebar().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(COLLAPSE_NAME))
        return if (named.count() > 0) named.first() else sidebar().getByRole(AriaRole.BUTTON).first()
    }

    private fun logoutButton(): Locator {
        val named = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(LOGOUT_NAME))
        return if (named.count() > 0) named.first() else sidebar().getByRole(AriaRole.BUTTON).last()
    }

    private fun menuToggle(): Locator {
        val named = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(MENU_NAME))
        return if (named.count() > 0) named.first() else header().getByRole(AriaRole.BUTTON).first()
    }

    companion object {
        const val ACTIVE_BG = "#155DFC"
        const val ACTIVE_TEXT = "#FFFFFF"
        const val COLLAPSED_MAX_WIDTH = 120.0
        const val EXPANDED_WIDTH = 256.0
        const val PRODUCT_NAME = "CP Swine Farm System"

        val MENU_EN = listOf(
            "Dashboard", "AI Events", "Camera Wall", "Camera Playback", "Camera Management", "Edge Devices",
            "AI Model Library", "User Management",
            "FaceID Access Control", "Face Monitoring", "Vehicle Access Control", "Pig Counting", "PPE Compliance",
        )
        val MENU_VI = listOf(
            "Bảng điều khiển", "Sự kiện AI", "Màn hình camera", "Xem lại camera", "Quản lý camera", "Thiết bị Edge",
            "Thư viện mô hình AI", "Quản lý người dùng",
            "Kiểm soát FaceID", "Giám sát khuôn mặt", "Kiểm soát xe", "Đếm heo", "Tuân thủ PPE",
        )
        const val GROUP_EN = "APPLICATIONS"
        const val GROUP_VI = "ỨNG DỤNG"

        private val LOGOUT_NAME = Pattern.compile("log ?out|sign ?out|đăng xuất", Pattern.CASE_INSENSITIVE)
        private val MENU_NAME = Pattern.compile("menu", Pattern.CASE_INSENSITIVE)
        private val COLLAPSE_NAME = Pattern.compile("collapse|thu gọn|toggle sidebar", Pattern.CASE_INSENSITIVE)
    }
}
