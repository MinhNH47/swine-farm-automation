package com.nextrobotics.swinefarm.pages.user

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor

/** Tab nhóm quyền của `/users`: 4 thẻ nhóm, bảng quyền và hộp chỉnh sửa quyền. */
class PermissionGroupsPage(tab: Page? = null) : BasePage(tab) {

    enum class Icon(internal val css: String) { LOCK("svg.lucide-lock"), PENCIL("svg.lucide-pencil") }

    data class GroupCard(
        val name: String,
        val level: String,
        val description: String,
        val users: String,
        val hasUsersIcon: Boolean,
        val action: String,
        val icon: Icon?,
        val box: BoundingBox?,
        val levelBox: BoundingBox?,
        val actionBox: BoundingBox?,
    ) {
        val userCount: Int? get() = Regex("""\d+""").find(users)?.value?.toIntOrNull()
    }

    data class ActionStyle(val color: CssColor.Rgba, val border: CssColor.Rgba)
    data class Column(val name: String, val level: String, val icon: Icon?)

    /** [allowed] null khi ô là nhãn chữ [text] (quyền quản lý người dùng). */
    data class Cell(val allowed: Boolean?, val text: String)

    /** [description] rỗng khi dòng không có mô tả. */
    data class PermissionRow(val name: String, val description: String, val cells: List<Cell>)
    data class Switch(val name: String, val on: Boolean, val color: CssColor.Rgba)
    data class Choice(val text: String, val selected: Boolean, val background: CssColor.Rgba)

    fun waitForGroups(timeoutMs: Number): Boolean = appears(cardLocators().first(), timeoutMs)

    // ── 4 thẻ ─────────────────────────────────────────────────────────────────

    fun hasShieldIcon(): Boolean = levelsLine().locator("svg.lucide-shield").isVisible

    fun levelsTitle(): String = levelsLine().locator("> span").first().innerText().trim()

    fun levelsNote(): String = levelsLine().locator("> span").last().innerText().trim()

    fun levelsNoteColor(): CssColor.Rgba = colorOf(levelsLine().locator("> span").last(), "color")

    fun cards(): List<GroupCard> = cardLocators().all().map { card ->
        val header = card.locator("> div").first().locator("> span")
        val footer = card.locator("> div").last()
        val action = footer.locator("> *").last()
        val users = footer.locator("> *").first()
        GroupCard(
            header.first().innerText().trim(), header.last().innerText().trim(), card.locator("> p").innerText().trim(),
            users.innerText().trim(), users.locator("svg.lucide-users").isVisible, action.innerText().trim(), iconOf(action),
            boxOf(card), boxOf(header.last()), boxOf(action),
        )
    }

    fun actionStyle(group: Int): ActionStyle = cardAction(group).let {
        ActionStyle(colorOf(it, "color"), colorOf(it, "border-top-color"))
    }

    fun clickCardAction(group: Int) = cardAction(group).click()

    /** Bấm bằng chuột kể cả khi nút ở thẻ đang khóa. */
    fun pressCardAction(group: Int) = cardAction(group).click(PRESS_LOCKED)

    // ── Bảng quyền ────────────────────────────────────────────────────────────

    fun matrixBox(): BoundingBox? = boxOf(matrix())

    fun matrixHeading(): List<String> = matrix().locator("> div").first().locator("p").allInnerTexts().map(String::trim)

    fun legend(): List<String> = matrix().locator("> div").first().locator("span:has(> svg)").allInnerTexts().map(String::trim)

    fun permissionHeader(): String = matrix().getByRole(AriaRole.COLUMNHEADER).first().innerText().trim()

    fun columns(): List<Column> = matrix().getByRole(AriaRole.COLUMNHEADER).all().drop(1).map {
        val spans = it.locator("> div > span")
        Column(spans.first().innerText().trim(), spans.last().innerText().trim(), iconOf(it))
    }

    fun permissionRows(): List<PermissionRow> = matrix().locator("tbody tr").all().map { row ->
        val cells = row.locator("td").all()
        val label = cells.first().locator("> div")
        PermissionRow(
            label.first().innerText().trim(), if (label.count() > 1) label.last().innerText().trim() else "",
            cells.drop(1).map { cell ->
                val allowed = when {
                    cell.locator(ALLOWED).isVisible -> true
                    cell.locator(DENIED).isVisible -> false
                    else -> null
                }
                Cell(allowed, cell.innerText().trim())
            },
        )
    }

    fun allowedColor(): CssColor.Rgba = colorOf(matrix().locator("tbody $ALLOWED").first(), "color")

    fun deniedColor(): CssColor.Rgba = colorOf(matrix().locator("tbody $DENIED").first(), "color")

    fun clickColumnIcon(group: Int) = columnHeader(group).locator("button").click()
    fun canEditColumn(group: Int): Boolean = columnHeader(group).locator("button:has(svg.lucide-pencil)").let { it.isVisible && it.isEnabled }

    /** Bấm bằng chuột vào icon khóa hoặc icon bút ở đầu cột, kể cả khi icon không bấm được. */
    fun pressColumnIcon(group: Int) = columnHeader(group).locator("svg").click(PRESS_LOCKED)

    // ── Hộp chỉnh sửa quyền ───────────────────────────────────────────────────

    fun dialogTitle(): String = dialog().getByRole(AriaRole.HEADING).innerText().lines().joinToString(" ") { it.trim() }.trim()

    fun dialogSubtitle(): String = dialog().getByRole(AriaRole.HEADING).locator("xpath=following-sibling::p[1]").innerText().trim()

    fun hasCloseButton(): Boolean = closeButton().isVisible

    fun closeDialog() = closeButton().click()

    fun dialogOpen(): Boolean = dialog().isVisible

    /** Bấm công tắc có tên [name] như ở bảng quyền. */
    fun toggle(name: String) {
        val index = switches().withIndex().singleOrNull { it.value.name == name }?.index
        checkNotNull(index) { "Hộp chỉnh sửa quyền không có đúng một công tắc \"$name\"" }
        toggleAt(index)
    }

    /** Bấm công tắc thứ [index], dùng khi hộp có thể đang ở ngôn ngữ khác. */
    fun toggleAt(index: Int) = switchButtons().nth(index).click()

    /** Bấm nút lưu, là nút cuối ở chân hộp. */
    fun save() = footerButtons().last().click()

    fun switches(): List<Switch> = switchButtons().all().map {
        Switch(
            it.locator("xpath=..").locator("p").first().innerText().trim(),
            it.getAttribute("aria-checked") == "true", effectiveBackground(it.locator("> span")),
        )
    }

    fun userChoices(): List<Choice> = userManagement().locator("label").all().map {
        Choice(it.innerText().trim(), it.locator("input").isChecked, colorOf(it, "background-color"))
    }

    /** Bấm bằng chuột vào lựa chọn thứ [index], kể cả khi lựa chọn đang khóa. */
    fun pressUserChoice(index: Int) = userManagement().locator("label").nth(index).click(PRESS_LOCKED)

    fun userManagementTexts(): List<String> =
        userManagement().locator("xpath=..").locator("> p").allInnerTexts().map(String::trim)

    fun dialogNote(): String = dialogFooter().locator("p:has(svg.lucide-info)").innerText().trim()

    fun dialogButtons(): List<String> = footerButtons().allInnerTexts().map(String::trim)

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun levelsLine(): Locator = page.locator("p:has(> svg.lucide-shield)").first()

    private fun cardLocators(): Locator = levelsLine().locator("xpath=following-sibling::div[1]/div")

    private fun cardAction(group: Int): Locator = cardLocators().nth(group).locator("> div").last().locator("> *").last()

    private fun matrix(): Locator = levelsLine().locator("xpath=../following-sibling::div[1]")

    private fun columnHeader(group: Int): Locator = matrix().getByRole(AriaRole.COLUMNHEADER).nth(group + 1)

    private fun dialog(): Locator = page.locator("[role=dialog][aria-modal=true]:visible").first()

    private fun closeButton(): Locator = dialog().locator("button:has(svg.lucide-x)")

    private fun userManagement(): Locator = dialog().getByRole(AriaRole.RADIOGROUP)

    private fun switchButtons(): Locator = dialog().getByRole(AriaRole.SWITCH)

    private fun dialogFooter(): Locator = dialog().locator("> div").last()

    private fun footerButtons(): Locator = dialogFooter().getByRole(AriaRole.BUTTON)

    private fun iconOf(parent: Locator): Icon? = Icon.entries.firstOrNull { parent.locator(it.css).isVisible }

    companion object {
        /** Thứ tự thẻ nhóm và cột của bảng quyền. */
        val GROUPS_EN = listOf("System Admin", "Farm Manager", "Pigpro", "Operator")
        private val PRESS_LOCKED = Locator.ClickOptions().setForce(true)
        private const val ALLOWED = "svg.lucide-circle-check-big"
        private const val DENIED = "svg.lucide-circle-x"
    }
}
