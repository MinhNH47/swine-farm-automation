package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.TimeoutError
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TextMatch
import java.util.regex.Pattern

/**
 * Sidebar chung của mọi trang sau đăng nhập: đầu sidebar (logo, tên sản phẩm, nút thu gọn),
 * công tắc EN/VI, menu (role navigation), thẻ tài khoản.
 *
 * Web không dùng thẻ `aside`: sidebar là khối nhỏ nhất chứa navigation và nút thu gọn.
 */
class NavBarPage(tab: Page? = null) : BasePage(tab) {

    /**
     * 1 mục menu: tên (không kèm số), có icon, chữ ô số cạnh tên (null khi không có),
     * icon nằm bên trái chữ (null khi mục không còn chữ, ví dụ sidebar thu gọn).
     */
    data class MenuItem(
        val name: String,
        val hasIcon: Boolean,
        val badge: String?,
        val iconLeftOfText: Boolean? = null,
    )

    data class AccountCard(val fullName: String?, val role: String?, val hasAvatar: Boolean, val hasLogoutIcon: Boolean)

    data class ProductName(val text: String, val lineCount: Int, val color: CssColor.Rgba, val fontWeight: Int, val box: BoundingBox?)

    data class GroupLabel(val visible: Boolean, val renderedText: String, val color: CssColor.Rgba?, val box: BoundingBox?)

    // ── Sidebar ───────────────────────────────────────────────────────────────

    /** Chờ sidebar (navigation) hiện; false khi hết giờ. */
    fun waitForSidebar(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(nav(), timeoutMs)

    fun sidebarBox(): BoundingBox? = boxOf(sidebar())

    fun sidebarWidth(): Double? = sidebarBox()?.width

    fun sidebarBackground(): CssColor.Rgba = colorOf(sidebar(), "background-color")

    /** Chữ đang hiển thị trong sidebar (`innerText`, đã áp dụng text-transform). */
    fun sidebarText(): String = sidebar().innerText()

    /** true khi sidebar hiển thị và nằm trong viewport (trên điện thoại mặc định ẩn). */
    fun isSidebarShown(): Boolean {
        val s = sidebar()
        if (!s.isVisible) return false
        val box = boxOf(s) ?: return false
        return box.x + box.width > 1 && box.width > 1
    }

    fun isMobileSidebarOnScreen(): Boolean =
        nav().isVisible && nav().evaluate(
            "el => { const b = el.getBoundingClientRect(); return b.width > 0 && b.right > 1 && b.left < innerWidth; }",
        ) == true

    fun tapLanguage(code: String) = languageButton(code).tap()

    fun tapLogout() = logoutButton().tap()

    fun scrollToAccountCard() = accountCardBlock().scrollIntoViewIfNeeded()

    fun isAccountCardInViewport(): Boolean = accountCardBlock().evaluate(
        """e => {
            const r = e.getBoundingClientRect();
            return r.width > 0 && r.height > 0 && r.left >= -1 && r.right <= innerWidth + 1 &&
                r.top >= -1 && r.bottom <= innerHeight + 1;
        }""",
    ) == true

    fun menuIconShapes(): List<String> = menuLinks().evaluateAll(
        """links => links.map(link => link.querySelector('svg')?.innerHTML || link.querySelector('img')?.getAttribute('src') || '')""",
    ).let { (it as List<*>).filterIsInstance<String>() }

    fun clickLanguage(code: String) = languageButton(code).click()

    fun observeSimultaneousLanguageSelection() =
        CssColor.watchBackgroundPair(languageButton("EN"), languageButton("VI"))

    fun sawSimultaneousLanguageSelection(): Boolean = CssColor.recordedBluePair(languageButton("EN"))

    fun tapMenu(name: String) {
        menuItem(name).tap()
    }

    /** Đo phần navigation trong viewport vì sidebar mobile không có nút thu gọn. */
    fun isMobileSidebarVisible(): Boolean = navigationAreas().evaluateAll(
        """els => els.some(e => {
            const r = e.getBoundingClientRect();
            return r.width > 0 && r.height > 0 && r.right > 1 && r.left < innerWidth &&
                r.bottom > 0 && r.top < innerHeight;
        })""",
    ) == true

    /** Sau logout ở tab khác, điều hướng về Login có thể xảy ra trong lúc bấm menu. */
    fun clickMenuIfSignedIn(name: String) {
        if (currentPath() == LoginPage.PATH) return
        try {
            menuItem(name).click(Locator.ClickOptions().setTimeout(4_000.0))
        } catch (e: TimeoutError) {
            if (currentPath() != LoginPage.PATH) throw e
        }
    }

    // ── Menu ──────────────────────────────────────────────────────────────────

    /** Mục menu đang hiển thị theo thứ tự; khi sidebar thu gọn, tên lấy từ thuộc tính title. */
    fun menuItems(): List<MenuItem> {
        @Suppress("UNCHECKED_CAST")
        val raw = menuLinks().evaluateAll(
            """els => els.filter(e => { const r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0; })
                 .map(e => {
                   const t = (e.innerText || '').replace(/\s+/g, ' ').trim();
                   const m = t.match(/^(.*?)(?:\s+(\d[\d,]*\+?))?$/);
                   const svg = [...e.querySelectorAll('svg, img')].find(i => { const b = i.getBoundingClientRect(); return b.width > 0 && b.height > 0; });
                   let textLeft = null;
                   const w = document.createTreeWalker(e, NodeFilter.SHOW_TEXT);
                   for (let n = w.nextNode(); n; n = w.nextNode()) {
                     if (!n.textContent.trim()) continue;
                     const rg = document.createRange(); rg.selectNodeContents(n);
                     const rect = [...rg.getClientRects()].find(x => x.width > 0);
                     if (rect) { textLeft = rect.left; break; }
                   }
                   const iconLeft = (svg && textLeft !== null) ? svg.getBoundingClientRect().right <= textLeft + 1 : null;
                   return { name: (m && m[1]) || e.getAttribute('title') || e.getAttribute('aria-label') || '',
                            badge: (m && m[2]) || null, icon: !!svg, iconLeft };
                 })""",
        ) as List<Map<String, Any?>>
        return raw.map {
            MenuItem(it["name"].toString(), it["icon"] == true, it["badge"] as String?,
                it["iconLeft"] as Boolean?)
        }
    }

    fun menuNames(): List<String> = menuItems().map { it.name }

    fun menuPaths(): List<String> = menuLinks().all().map { it.getAttribute("href").orEmpty() }

    /** Chữ đang hiển thị trong link, không dùng title làm fallback khi sidebar thu gọn. */
    fun visibleMenuLabels(): List<String> =
        menuLinks().allInnerTexts().map { it.trim().replace(Regex("""\s+\d[\d,]*\+?$"""), "") }

    /**
     * Bấm mục [name] rồi chờ tối đa [settleMs] cho nền mục chuyển xong sang màu mục đang mở
     * (web có hiệu ứng chuyển màu). Không khẳng định gì: test tự kiểm màu sau đó.
     */
    fun clickMenu(name: String, settleMs: Number = 2_000, timeoutMs: Number = EnvConfig.defaultTimeoutMs) {
        menuItem(name).click(Locator.ClickOptions().setTimeout(timeoutMs.toDouble()))
        // Playwright hiểu timeout 0 là chờ vô hạn. TC đo thời gian mở trang bỏ qua hiệu ứng màu.
        if (settleMs.toLong() > 0) waitUntil(settleMs) { menuBackground(name).matches(ACTIVE_BG) }
    }

    fun menuItemBox(name: String): BoundingBox? = boxOf(menuItem(name))

    fun menuIsAvailable(name: String): Boolean {
        val item = menuItem(name)
        return item.isVisible && item.isEnabled && item.evaluate("""e => {
            const s = getComputedStyle(e);
            return s.pointerEvents !== 'none' && Number(s.opacity) === 1;
        }""") == true
    }

    fun missingMobileSidebarControls(): List<String> {
        val sidebar = mobileSidebar() ?: return listOf("sidebar")
        return buildList {
            if (!sidebar.getByRole(AriaRole.IMG).first().isVisible) add("logo")
            if (!sidebar.getByText(PRODUCT_NAME, Locator.GetByTextOptions().setExact(true)).isVisible) add(PRODUCT_NAME)
            for (code in listOf("EN", "VI")) {
                if (!sidebar.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(TextMatch.endsWithWord(code))).isVisible) add(code)
            }
            val label = groupLabel()
            if (!label.visible || label.renderedText != GROUP_EN) add(GROUP_EN)
        }
    }

    fun mobileMenuVisible(): Boolean = mobileMenu().isVisible

    fun tapMobileMenu() = mobileMenu().tap()

    fun openMobileMenu() = mobileMenu().click()

    fun mobileSidebarVisible(): Boolean = nav().evaluateAll("""els => els.some(e => {
        const r = e.getBoundingClientRect(), s = getComputedStyle(e);
        return r.width > 0 && r.height > 0 && r.right > 1 && r.left < innerWidth &&
            r.bottom > 0 && r.top < innerHeight && s.visibility !== 'hidden';
    })""") == true

    fun mobileSidebarOverlaysContent(): Boolean {
        val sidebar = mobileSidebar() ?: return false
        return sidebar.evaluate("""e => {
            const r = e.getBoundingClientRect();
            return Math.abs(r.left) <= 1 && r.right > 1 && r.width < innerWidth;
        }""") == true
    }

    fun selectMobileMenu(name: String) = menuItem(name).click()

    fun scrollToMobileAccount(): Boolean {
        val button = logoutButton()
        if (!button.isVisible) return false
        button.scrollIntoViewIfNeeded()
        return button.evaluate("""e => {
            const r = e.getBoundingClientRect();
            return r.left >= 0 && r.right <= innerWidth && r.top >= 0 && r.bottom <= innerHeight &&
                e.contains(document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2));
        }""") == true
    }

    /** Màu nền của mục [name]; mục đang mở là `#155DFC`. */
    fun menuBackground(name: String): CssColor.Rgba = colorOf(menuItem(name), "background-color")

    fun menuTextColor(name: String): CssColor.Rgba = colorOf(menuItem(name), "color")

    /** Màu icon (thuộc tính `color` của svg, nét vẽ dùng currentColor). */
    fun menuIconColor(name: String): CssColor.Rgba = colorOf(menuItem(name).locator("svg").first(), "color")

    /** Bán kính bo 4 góc (px): trên trái, trên phải, dưới phải, dưới trái. */
    fun menuBorderRadii(name: String): List<Double> {
        @Suppress("UNCHECKED_CAST")
        val r = menuItem(name).evaluate(
            """e => { const s = getComputedStyle(e);
                      return [s.borderTopLeftRadius, s.borderTopRightRadius, s.borderBottomRightRadius, s.borderBottomLeftRadius]
                        .map(v => parseFloat(v) || 0); }""",
        ) as List<Number>
        return r.map { it.toDouble() }
    }

    fun menuTypography(name: String) = menuItem(name).textStyle()

    fun productTypography() = productLabel().textStyle()

    /** font-weight của chữ trong mục [name]. */
    fun menuFontWeight(name: String): Int = (menuItem(name).evaluate(TEXT_WEIGHT_JS) as Number).toInt()

    /** Đợi cả mục mới và mục cũ hoàn tất các transition màu trước khi đo. */
    fun waitForMenuColorsToSettle(timeoutMs: Number): Boolean = waitUntil(timeoutMs) {
        nav().evaluate(
            """nav => !nav.getAnimations({ subtree: true }).some(a =>
                   a instanceof CSSTransition &&
                   (a.transitionProperty === 'background-color' || a.transitionProperty === 'color') &&
                   (a.pending || a.playState === 'running'))""",
        ) as Boolean
    }

    /** Các mục đang có nền `#155DFC`. */
    fun activeMenuNames(): List<String> = menuNames().filter { menuBackground(it).matches(ACTIVE_BG) }

    fun menuItemBadgeText(name: String): String? = menuItems().firstOrNull { it.name == name }?.badge

    /** Màu chữ và nền của phần tử hiển thị số bên cạnh tên mục. */
    fun menuItemBadgeColors(name: String, text: String): Pair<CssColor.Rgba, CssColor.Rgba>? {
        val badge = menuItem(name).getByText(text, Locator.GetByTextOptions().setExact(true)).first()
        return if (badge.isVisible) colorOf(badge, "color") to effectiveBackground(badge) else null
    }

    /** Tên các mục có chữ bị cắt, xuống dòng hoặc tràn khỏi sidebar. */
    fun menuItemsClipped(allowWrapping: Boolean = false): List<String> {
        val right = sidebarBox()?.let { it.x + it.width } ?: return emptyList()
        @Suppress("UNCHECKED_CAST")
        return menuLinks().evaluateAll(
            """(els, [right, allowWrapping]) => els.filter(e => {
                 const r = e.getBoundingClientRect(); if (r.width === 0) return false;
                 if (r.right > right + 1) return true;
                 const w = document.createTreeWalker(e, NodeFilter.SHOW_TEXT);
                 for (let t = w.nextNode(); t; t = w.nextNode()) {
                   if (!t.textContent.trim()) continue;
                   const p = t.parentElement;
                   if (p.scrollWidth > p.clientWidth + 1 && getComputedStyle(p).overflow !== 'visible') return true;
                   const rg = document.createRange(); rg.selectNodeContents(t);
                   const rects = [...rg.getClientRects()].filter(x => x.width > 0);
                   if (allowWrapping && rects.some(x => x.left < r.left - 1 || x.right > r.right + 1 ||
                       x.top < r.top - 1 || x.bottom > r.bottom + 1)) return true;
                   const tops = new Set(rects.map(x => Math.round(x.top)));
                   if (!allowWrapping && tops.size > 1) return true;
                 }
                 return false;
               }).map(e => (e.innerText || e.getAttribute('title') || '').trim())""",
            listOf(right, allowWrapping),
        ) as List<String>
    }

    /** Nhãn nhóm ứng dụng ("APPLICATIONS" / "ỨNG DỤNG"): đoạn chữ trong navigation. */
    fun groupLabel(): GroupLabel {
        val label = nav().getByRole(AriaRole.PARAGRAPH).first()
        if (!label.isVisible) return GroupLabel(false, "", null, null)
        return GroupLabel(true, label.innerText().trim(), colorOf(label, "color"), boxOf(label))
    }

    /** Vị trí y (px) các đường kẻ ngang trong sidebar (viền trên/dưới của khối rộng từ 40% sidebar, hoặc thẻ hr). */
    fun sidebarDividerYs(): List<Double> {
        @Suppress("UNCHECKED_CAST")
        val ys = sidebar().evaluate(
            """root => {
                 const sw = root.getBoundingClientRect().width; const out = [];
                 for (const el of root.querySelectorAll('*')) {
                   const r = el.getBoundingClientRect(); if (r.width < sw * 0.4 || r.height === 0) continue;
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

    fun navBox(): BoundingBox? = boxOf(nav())

    // ── Đầu sidebar ───────────────────────────────────────────────────────────

    fun isLogoVisible(): Boolean = logo().isVisible

    fun logoBox(): BoundingBox? = boxOf(logo())

    /** Tên sản phẩm "CP Swine Farm System"; null khi không hiển thị (sidebar thu gọn). */
    fun productName(): ProductName? {
        val name = productLabel()
        if (!name.isVisible) return null
        val lines = (name.evaluate(
            """e => { const rg = document.createRange(); rg.selectNodeContents(e);
                      return new Set([...rg.getClientRects()].filter(r => r.width > 0).map(r => Math.round(r.top))).size; }""",
        ) as Number).toInt()
        return ProductName(
            text = name.innerText().trim(),
            lineCount = lines,
            color = colorOf(name, "color"),
            fontWeight = (name.evaluate(TEXT_WEIGHT_JS) as Number).toInt(),
            box = boxOf(name),
        )
    }

    // ── Thu gọn ───────────────────────────────────────────────────────────────

    fun collapseButtonBox(): BoundingBox? = boxOf(toggleButton())

    /** Tên truy cập của nút thu gọn/mở rộng ("Collapse sidebar" / "Expand sidebar"). */
    fun toggleButtonName(): String? = toggleButton().getAttribute("aria-label") ?: toggleButton().getAttribute("title")

    /** Bấm nút thu gọn rồi chờ sidebar hẹp lại. */
    fun collapse() {
        toggleButton().click()
        waitUntil(3_000) { isCollapsed() }
    }

    /** Bấm nút mở rộng rồi chờ sidebar rộng ra. */
    fun expand() {
        toggleButton().click()
        waitUntil(3_000) { !isCollapsed() }
    }

    /** true khi sidebar chỉ còn thanh icon (hẹp hơn [maxWidthPx]). */
    fun isCollapsed(maxWidthPx: Double = COLLAPSED_MAX_WIDTH): Boolean = (sidebarWidth() ?: 0.0) < maxWidthPx

    // ── Ngôn ngữ ──────────────────────────────────────────────────────────────

    fun isLanguageButtonVisible(code: String): Boolean = languageButton(code).isVisible

    fun languageButtonBox(code: String): BoundingBox? = boxOf(languageButton(code))

    /**
     * Bấm nút ngôn ngữ [code] (`EN` / `VI`), chờ menu đổi sang ngôn ngữ đó, rồi chờ tối đa [settleMs]
     * cho nền nút chuyển màu xong (hết trong suốt). Không khẳng định gì: test tự kiểm màu sau đó.
     */
    fun switchLanguage(code: String, settleMs: Number = 2_000) {
        languageButton(code).click()
        val expected = if (code.equals("VI", true)) MENU_VI.first() else MENU_EN.first()
        waitUntil(5_000) { menuNames().firstOrNull() == expected || isCollapsed() }
        waitUntil(settleMs) { languageButtonBackground(code).a == 255 }
    }

    fun languageButtonBackground(code: String): CssColor.Rgba = colorOf(languageButton(code), "background-color")

    fun languageButtonTextColor(code: String): CssColor.Rgba = colorOf(languageButton(code), "color")

    /** Màu nền nhìn thấy sau nút ngôn ngữ (nền của chính nút hoặc của sidebar). */
    fun languageButtonEffectiveBackground(code: String): CssColor.Rgba = effectiveBackground(languageButton(code))

    // ── Tài khoản ─────────────────────────────────────────────────────────────

    /** Thẻ tài khoản ở đáy sidebar: dòng 1 họ tên, dòng 2 nhóm quyền. */
    fun accountCard(): AccountCard {
        val card = accountCardBlock()
        val lines = card.getByRole(AriaRole.PARAGRAPH).allInnerTexts().map { it.trim() }.filter { it.isNotEmpty() }
        val avatar = card.getByRole(AriaRole.IMG).first()
        return AccountCard(
            fullName = lines.getOrNull(0),
            role = lines.getOrNull(1),
            hasAvatar = avatar.isVisible,
            hasLogoutIcon = logoutButton().locator("svg").count() > 0,
        )
    }

    fun accountCardBox(): BoundingBox? = boxOf(accountCardBlock())

    fun accountNameColor(): CssColor.Rgba = colorOf(accountCardBlock().getByRole(AriaRole.PARAGRAPH).nth(0), "color")

    fun accountRoleColor(): CssColor.Rgba = colorOf(accountCardBlock().getByRole(AriaRole.PARAGRAPH).nth(1), "color")

    /** Màu nền avatar: nền gần nhất không trong suốt quanh icon avatar. */
    fun avatarBackground(): CssColor.Rgba = effectiveBackground(accountCardBlock().getByRole(AriaRole.IMG).first())

    /** true khi khối nền của avatar bo tròn (bán kính từ 45% cạnh nhỏ). */
    fun isAvatarRound(): Boolean =
        accountCardBlock().getByRole(AriaRole.IMG).first().evaluate(
            """i => { for (let n = i; n; n = n.parentElement) {
                        const s = getComputedStyle(n); const bg = s.backgroundColor;
                        if (bg && bg !== 'transparent' && !/rgba\(.*,\s*0\)$/.test(bg)) {
                          const r = n.getBoundingClientRect();
                          return (parseFloat(s.borderTopLeftRadius) || 0) >= Math.min(r.width, r.height) * 0.45;
                        }
                      }
                      return false; }""",
        ) as Boolean

    fun logoutBox(): BoundingBox? = boxOf(logoutButton())

    fun isLogoutVisible(): Boolean = logoutButton().isVisible

    fun logout() {
        logoutButton().click()
    }

    // ── Locator (theo aria snapshot) ──────────────────────────────────────────

    private fun navigationAreas(): Locator = page.getByRole(AriaRole.NAVIGATION)

    private fun nav(): Locator = navigationAreas().first()

    private fun mobileMenu(): Locator = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(MOBILE_MENU))
        .or(page.locator("button:has(svg.lucide-menu)")).first()

    private fun mobileSidebar(): Locator? = DomProbe.mark(nav(), """e => {
        for (let p = e; p; p = p.parentElement) {
            if (/fixed|absolute/.test(getComputedStyle(p).position) && p.getBoundingClientRect().width < innerWidth) return p;
        }
        return null;
    }""")

    private fun menuLinks(): Locator = nav().getByRole(AriaRole.LINK)

    private fun toggleButton(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(TOGGLE_NAME)).first()

    /** Khối chứa navigation và nút thu gọn trên desktop hoặc thẻ đăng xuất trong drawer mobile. */
    private fun sidebar(): Locator =
        page.locator("div").filter(Locator.FilterOptions().setHas(nav()))
            .filter(Locator.FilterOptions().setHas(toggleButton().or(logoutButton()))).last()

    /** Mục menu [name]; tên truy cập có thể kèm số chưa đọc ("AI Events 1039"). */
    private fun menuItem(name: String): Locator =
        nav().getByRole(AriaRole.LINK, Locator.GetByRoleOptions().setName(TextMatch.exactWithOptionalCount(name))).first()

    private fun productLabel(): Locator =
        sidebar().getByText(PRODUCT_NAME, Locator.GetByTextOptions().setExact(true)).first()

    private fun logo(): Locator = sidebar().getByRole(AriaRole.IMG).first()

    private fun languageButton(code: String): Locator =
        sidebar().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(TextMatch.endsWithWord(code))).first()

    private fun logoutButton(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(LOGOUT_NAME)).first()

    /** Khối nhỏ nhất chứa nút đăng xuất và các dòng chữ của thẻ tài khoản. */
    private fun accountCardBlock(): Locator =
        page.locator("div").filter(Locator.FilterOptions().setHas(logoutButton()))
            .filter(Locator.FilterOptions().setHas(page.getByRole(AriaRole.PARAGRAPH))).last()

    companion object {
        const val ACTIVE_BG = "#155DFC"
        const val ACTIVE_TEXT = "#FFFFFF"
        const val INACTIVE_TEXT = "#CAD5E2"
        const val COLLAPSED_MAX_WIDTH = 120.0
        const val PRODUCT_NAME = "CP Swine Farm System"
        const val MAIN_MENU_COUNT = 7
        const val ADMIN_MENU_COUNT = 12
        const val EVENTS_MENU_EN = "AI Events"
        const val EVENTS_MENU_VI = "Sự kiện AI"
        const val WALL_MENU_EN = "Camera Wall"
        const val WALL_MENU_VI = "Màn hình camera"
        const val CAMERA_MANAGEMENT_EN = "Camera Management"
        const val USER_MANAGEMENT_EN = "User Management"
        const val USER_MANAGEMENT_VI = "Quản lý người dùng"
        const val FACEID_MENU_EN = "FaceID Access Control"
        const val FACEID_MENU_VI = "Kiểm soát FaceID"
        const val PPE_MENU_VI = "Tuân thủ PPE"

        /** 12 mục theo thứ tự trên sidebar, gồm 7 mục chính và 5 ứng dụng. */
        val MENU_EN = listOf(
            "Dashboard", EVENTS_MENU_EN, WALL_MENU_EN, "Camera Playback", CAMERA_MANAGEMENT_EN, "Edge Devices",
            USER_MANAGEMENT_EN,
            FACEID_MENU_EN, "Face Monitoring", "Vehicle Access Control", "Pig Counting", "PPE Compliance",
        )
        val MENU_VI = listOf(
            "Bảng điều khiển", EVENTS_MENU_VI, WALL_MENU_VI, "Xem lại camera", "Quản lý camera", "Thiết bị Edge",
            USER_MANAGEMENT_VI,
            FACEID_MENU_VI, "Giám sát khuôn mặt", "Kiểm soát xe", "Đếm heo", PPE_MENU_VI,
        )
        const val GROUP_EN = "APPLICATIONS"
        const val GROUP_VI = "ỨNG DỤNG"

        /** Đường dẫn đã biết của các mục (theo TC). */
        val KNOWN_PATHS = mapOf(
            "Dashboard" to "/", EVENTS_MENU_EN to "/events", WALL_MENU_EN to "/camera-wall",
            "Camera Playback" to "/playback", CAMERA_MANAGEMENT_EN to "/camera-management", USER_MANAGEMENT_EN to "/users",
            FACEID_MENU_EN to "/applications/faceid-access-control",
        )

        private val LOGOUT_NAME = Pattern.compile("^(sign out|log ?out|đăng xuất)$", Pattern.CASE_INSENSITIVE)
        private val TOGGLE_NAME = Pattern.compile("^((collapse|expand) sidebar|thu gọn.*|mở rộng.*)$", Pattern.CASE_INSENSITIVE)
        private val MOBILE_MENU = Pattern.compile("^(?:open |toggle )?(?:menu|sidebar|navigation)$", Pattern.CASE_INSENSITIVE)

        private const val TEXT_WEIGHT_JS = """e => { const w = document.createTreeWalker(e, NodeFilter.SHOW_TEXT); let leaf = e;
            for (let t = w.nextNode(); t; t = w.nextNode()) { if (t.textContent.trim()) { leaf = t.parentElement; break; } }
            return parseInt(getComputedStyle(leaf).fontWeight, 10) || 400; }"""
    }
}
