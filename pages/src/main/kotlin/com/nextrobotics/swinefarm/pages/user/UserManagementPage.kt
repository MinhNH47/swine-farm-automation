package com.nextrobotics.swinefarm.pages.user

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TextMatch
import java.util.regex.Pattern

/** Trang `/users`: đầu trang, tab, box, thanh lọc và bảng tài khoản. */
class UserManagementPage(tab: Page? = null) : BasePage(tab) {

    enum class Tab { USERS, GROUPS }
    enum class Filter { GROUP, STATUS }
    enum class Action(internal val icon: String) { VIEW("lucide-eye"), EDIT("lucide-settings") }

    data class TabState(val text: String, val color: CssColor.Rgba, val underline: CssColor.Rgba)
    data class Metric(
        val label: String,
        val value: Int?,
        val hasUserIcon: Boolean,
        val color: CssColor.Rgba,
        val iconBackground: CssColor.Rgba,
        val box: BoundingBox?,
    )
    data class UserRow(val name: String, val email: String, val ownLabel: String?, val group: String, val lastLogin: String) {
        /** Báo cáo lỗi không in họ tên, email của tài khoản. */
        override fun toString(): String = "[$group, $lastLogin]"
    }
    data class ActionState(val enabled: Boolean, val color: CssColor.Rgba)
    data class InfoStyle(val background: CssColor.Rgba, val border: CssColor.Rgba, val color: CssColor.Rgba)

    // ── Đầu trang, tab, box ───────────────────────────────────────────────────

    fun waitForTitle(title: String, timeoutMs: Number): Boolean = appears(heading(title), timeoutMs)

    fun waitForRows(timeoutMs: Number): Boolean = appears(rowLocators().first(), timeoutMs)

    /** true khi trang đã đưa ra dữ liệu hoặc điều khiển quản lý tài khoản. */
    fun showsUserData(): Boolean = rowLocators().first().isVisible || info().isVisible || addButton().isVisible

    fun subtitle(): String = heading().locator("xpath=following-sibling::p[1]").innerText().trim()

    fun titleBox(): BoundingBox? = boxOf(heading())

    fun addText(): String = addButton().innerText().trim()

    fun addBox(): BoundingBox? = boxOf(addButton())

    fun addEnabled(): Boolean = addButton().let { it.isVisible && it.isEnabled }

    fun openAdd() = addButton().click()

    fun tabs(): List<TabState> = tabButtons().all().map {
        TabState(it.innerText().trim(), colorOf(it, "color"), colorOf(it, "border-bottom-color"))
    }

    fun userTabCount(): Int? = numberIn(tabButtons().first().innerText())

    fun openTab(tab: Tab) = tabButtons().nth(tab.ordinal).click()

    fun metrics(): List<Metric> = content().locator("div:has(> h2):has(> p):visible").all().map { card ->
        val value = card.locator("> h2")
        Metric(
            card.locator("> p").innerText().trim(), value.innerText().trim().toIntOrNull(),
            card.locator("svg.lucide-user").isVisible, colorOf(value, "color"),
            effectiveBackground(card.locator("svg").first()), boxOf(card),
        )
    }

    // ── Thanh lọc ─────────────────────────────────────────────────────────────

    fun searchPlaceholder(): String? = search().getAttribute("placeholder")

    fun searchValue(): String = search().inputValue()

    fun search(text: String) = search().fill(text)

    fun hasFilter(filter: Filter): Boolean = dropdown(filter).isVisible

    fun filterOptions(filter: Filter): List<String> =
        dropdown(filter).locator("option").allTextContents().map(String::trim)

    fun selectedFilter(filter: Filter): String = dropdown(filter).locator("option:checked").innerText().trim()

    fun selectFilter(filter: Filter, label: String) {
        dropdown(filter).selectOption(SelectOption().setLabel(label))
    }

    fun resetText(): String = resetButton().innerText().trim()

    fun resetFilters() = resetButton().click()

    /** Ô tìm, ô nhóm quyền, nút đặt lại theo thứ tự từ trái sang. */
    fun filterBoxes(): List<BoundingBox?> =
        listOf(search(), dropdown(Filter.GROUP), resetButton()).map(::boxOf)

    fun hasSearchIcon(): Boolean = search().locator("xpath=..").locator("svg.lucide-search").isVisible

    // ── Khung nhóm đang đăng nhập ─────────────────────────────────────────────

    fun infoText(): String = info().innerText().trim()

    fun infoBox(): BoundingBox? = boxOf(info())

    fun infoStyle(): InfoStyle = info().let {
        InfoStyle(colorOf(it, "background-color"), colorOf(it, "border-top-color"), colorOf(it, "color"))
    }

    /** Các đoạn chữ đậm (từ 600) trong khung. */
    fun infoBoldTexts(): List<String> = info().locator("*").all()
        .filter { (it.evaluate(BOLD_LEAF) as Boolean) }.map { it.innerText().trim() }

    // ── Bảng ──────────────────────────────────────────────────────────────────

    fun headers(): List<String> = table().getByRole(AriaRole.COLUMNHEADER).allInnerTexts().map(String::trim)

    fun shownText(): String = shown().innerText().trim()

    fun shownCount(): Int? = numberIn(shownText())

    fun rows(): List<UserRow> = (rowLocators().evaluateAll(READ_ROWS) as List<*>).map { raw ->
        val cells = raw as Map<*, *>
        fun text(key: String) = cells[key]?.toString().orEmpty()
        UserRow(text("name"), text("email"), text("own").ifEmpty { null }, text("group"), text("lastLogin"))
    }

    /** null khi dòng không có icon [action]. */
    fun action(email: String, action: Action): ActionState? {
        val button = actionButton(email, action)
        if (!button.isVisible) return null
        return ActionState(button.isEnabled, colorOf(button.locator("svg"), "color"))
    }

    /** Bấm bằng chuột kể cả khi icon đang khóa. */
    fun clickAction(email: String, action: Action) =
        actionButton(email, action).click(Locator.ClickOptions().setForce(true))

    /** Nút, icon xóa hoặc khóa tài khoản ở mọi dòng; rỗng khi không có. */
    fun removalControls(): List<String> = RemovalControls.within(rowLocators())

    /** Kiểm email ở ô đầu và bấm trong cùng một lượt DOM, không lưu chỉ số dòng qua lần render. */
    fun deletionUnavailable(email: String) = RemovalControls.protectedRow(rowLocators(), email, READ_ROWS)

    fun deleteEnabled(email: String): Boolean? = deleteAction(email, false)

    private fun deleteAction(email: String, click: Boolean): Boolean? =
        rowLocators().evaluateAll("""(rows, args) => {
            const data = ($READ_ROWS)(rows);
            const matches = rows.filter((_, i) => data[i].email === args.email);
            if (matches.length !== 1) return null;
            const buttons = [...matches[0].querySelectorAll('button')].filter(b =>
                b.getClientRects().length && getComputedStyle(b).visibility === 'visible' &&
                b.querySelector('svg[class*="lucide-trash"],svg.lucide-user-minus,svg.lucide-user-x'));
            if (buttons.length !== 1) return null;
            const button = buttons[0];
            if (button.matches(':disabled,[aria-disabled=true]') || getComputedStyle(button).pointerEvents === 'none') return false;
            if (args.click) button.click();
            return true;
        }""", mapOf("email" to email, "click" to click)) as? Boolean

    /** Mẫu bao gồm toàn bộ chữ trong hộp và cả hai nút, do dev cung cấp. */
    fun deleteConfirmed(email: String, template: String, confirm: String, cancel: String): Boolean {
        if (email.isBlank() || "{email}" !in template || confirm == cancel) return false
        if (deleteAction(email, true) != true) return false
        val dialog = page.locator("[role=dialog]:visible, [role=alertdialog]:visible, dialog[open]:visible")
        if (!appears(dialog)) return false
        val accepted = dialog.evaluate("""(box, args) => {
            const norm = s => s.trim().replace(/\s+/g, ' ');
            const buttons = [...box.querySelectorAll('button')].filter(b => b.getClientRects().length && !b.disabled);
            const matches = label => buttons.filter(b => norm(b.innerText) === label);
            const submit = matches(args.confirm);
            if (norm(box.innerText) !== norm(args.expected) || submit.length !== 1) {
                const back = matches(args.cancel);
                if (back.length === 1) back[0].click();
                return false;
            }
            submit[0].click();
            return true;
        }""", mapOf("expected" to template.replace("{email}", email), "confirm" to confirm, "cancel" to cancel)) == true
        if (!accepted && dialog.isVisible) page.keyboard().press("Escape")
        return accepted && waitUntil { !dialog.isVisible }
    }

    fun loginEntries(email: String, label: String): List<String> =
        page.locator("tbody tr:visible").allInnerTexts().filter { text ->
            label in text && text.split(Regex("""\s+""")).contains(email)
        }

    fun contentText(): String = content().innerText()

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun heading(): Locator = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setLevel(1)).first()

    private fun heading(title: String): Locator =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setLevel(1).setName(title).setExact(true))

    private fun content(): Locator = heading().locator("xpath=../../..")

    private fun addButton(): Locator = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(ADD_NAME))
        .filter(Locator.FilterOptions().setHas(page.locator("svg.lucide-plus")))

    private fun tabButtons(): Locator = content().locator("button.border-b-2:visible")

    private fun search(): Locator = content().locator("input[type=text]:visible")

    private fun dropdown(filter: Filter): Locator = content().locator("select:visible").nth(filter.ordinal)

    private fun resetButton(): Locator = content().locator("button:has(svg.lucide-funnel):visible")

    private fun info(): Locator = content().locator("div:has(> svg.lucide-info):visible").first()

    private fun shown(): Locator = info().locator("xpath=following-sibling::p[1]")

    private fun table(): Locator = content().getByRole(AriaRole.TABLE)

    private fun rowLocators(): Locator = content().locator("tbody tr:has(td:nth-child(4)):visible")

    private fun row(email: String): Locator =
        rowLocators().filter(Locator.FilterOptions().setHas(page.getByText(exactIgnoringCase(email))))

    private fun actionButton(email: String, action: Action): Locator =
        row(email).locator("button:has(svg.${action.icon})")

    private fun exactIgnoringCase(text: String): Pattern =
        Pattern.compile("^${TextMatch.escape(text)}$", Pattern.CASE_INSENSITIVE)

    private fun numberIn(text: String): Int? = NUMBER.find(text)?.value?.toIntOrNull()

    companion object {
        const val PATH = "/users"
        const val TITLE_EN = "User Management"
        const val TITLE_VI = "Quản lý người dùng"
        const val ADD_EN = "Add User"
        const val ADD_VI = "Thêm người dùng"

        private val ADD_NAME = Pattern.compile("^($ADD_EN|$ADD_VI)$")
        private val NUMBER = Regex("""\d+""")
        private const val BOLD_LEAF = """e => e.children.length === 0 && !!e.textContent.trim()
            && parseInt(getComputedStyle(e).fontWeight, 10) >= 600"""
        private const val READ_ROWS = """rows => rows.map(row => {
            const cells = row.querySelectorAll("td");
            const lines = [...cells[0].querySelectorAll("div")].filter(e => !e.querySelector("div") && e.textContent.trim());
            const email = lines.at(-1), nameLine = lines.at(-2), own = nameLine?.querySelector("span");
            const name = [...(nameLine?.childNodes || [])].filter(n => n.nodeType === Node.TEXT_NODE).map(n => n.textContent).join("");
            return { name: name.trim(), email: email?.textContent.trim(), own: own?.textContent.trim(),
                group: cells[1].innerText.trim(), lastLogin: cells[2].innerText.trim() };
        })"""
    }
}
