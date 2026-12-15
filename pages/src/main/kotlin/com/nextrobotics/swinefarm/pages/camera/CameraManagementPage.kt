package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import java.util.regex.Pattern

class CameraManagementPage(tab: Page? = null) : BasePage(tab) {
    private val layout = LayoutPage(tab)

    data class ButtonStyle(
        val background: CssColor.Rgba,
        val text: CssColor.Rgba,
        val border: CssColor.Rgba,
        val icon: CssColor.Rgba?,
    )

    data class ListedCamera(val id: String?, val name: String?, val zone: String)

    fun listedCameras(): List<ListedCamera> {
        val rows = page.locator("tbody tr:has(td:nth-child(2))")
        if (!appears(rows.first())) return emptyList()
        return rows.all().map { row ->
            val cells = row.locator("td")
            val identity = cells.nth(0).innerText().lineSequence().map(String::trim).filter(String::isNotBlank).toList()
            ListedCamera(identity.getOrNull(1), identity.firstOrNull(), cells.nth(1).innerText().trim())
        }
    }

    fun refreshStyle(): ButtonStyle = style(page.getByRole(
        AriaRole.BUTTON, Page.GetByRoleOptions().setName("Refresh All").setExact(true),
    ))

    fun addStyle(): ButtonStyle = style(
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(Pattern.compile("^(Add|Add Camera)$", Pattern.CASE_INSENSITIVE)))
            .or(page.locator("button:has(svg.lucide-plus)").and(page.getByRole(AriaRole.BUTTON))),
    )

    fun firstCamera(): String? {
        val row = page.getByRole(AriaRole.ROW).filter(Locator.FilterOptions().setHas(page.getByRole(AriaRole.CELL))).first()
        if (!appears(row)) return null
        return row.getByRole(AriaRole.CELL).allInnerTexts().firstOrNull { it.isNotBlank() }?.trim()
    }

    fun cameraIdentity(name: String, zone: String): List<String> {
        val row = cameraRow(name).filter(Locator.FilterOptions().setHas(
            page.getByText(zone, Page.GetByTextOptions().setExact(true)),
        ))
        if (!row.isVisible) return emptyList()
        val nameCell = row.getByRole(AriaRole.CELL).first()
        return nameCell.innerText().lines().map(String::trim).filter(String::isNotBlank) +
            row.getByText(zone, Locator.GetByTextOptions().setExact(true)).innerText().trim()
    }

    fun hasVietnameseControls(): Boolean =
        page.getByRole(AriaRole.COLUMNHEADER, Page.GetByRoleOptions().setName("KHU VỰC").setExact(true)).isVisible &&
            page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Làm mới tất cả").setExact(true)).isVisible

    fun hasCamera(cameraId: String): Boolean = cameraRow(cameraId).isVisible

    fun isCameraTableVisible(): Boolean = tables().filter(Locator.FilterOptions().setHas(
        page.getByRole(AriaRole.COLUMNHEADER, Page.GetByRoleOptions().setName(CAMERA_HEADER)),
    )).first().isVisible

    fun hasErrorMessage(): Boolean =
        page.getByRole(AriaRole.ALERT).filter(Locator.FilterOptions().setHasText(ERROR_ALERT))
            .or(page.getByText(CAMERA_LOAD_ERROR)).or(page.locator("[data-type='error']"))
            .filter(Locator.FilterOptions().setVisible(true)).first().isVisible || layout.showsAccessDenied()

    fun summary(): List<Pair<String, Int?>> {
        val title = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(TITLE_EN).setExact(true))
        val cards = title.locator("xpath=../../..").locator(":scope > .grid > div")
            .filter(Locator.FilterOptions().setHas(page.locator("h2")))
        return cards.all().map { card ->
            card.locator(":scope > p").innerText().trim() to
                card.locator(":scope > h2").innerText().trim().replace(",", "").toIntOrNull()
        }
    }

    fun total(): Int? {
        val label = page.getByText(TOTAL_LABEL, Page.GetByTextOptions().setExact(true))
        if (!label.isVisible) return layout.metricNumber(TOTAL_LABEL_EN)
        return (label.evaluate(
            """e => {
                for (let box=e.parentElement,i=0; box && i<4; box=box.parentElement,i++) {
                    const line=box.innerText.split(/\n/).map(t=>t.trim()).find(t=>/^\d[\d,.]*$/.test(t));
                    if (line) return Number(line.replace(/[,.]/g,""));
                }
                return null;
            }""",
        ) as? Number)?.toInt()
    }

    fun listedCount(): Int? {
        val count = page.getByText(CAMERA_COUNT).filter(Locator.FilterOptions().setVisible(true)).last()
        return count.takeIf { it.isVisible }?.innerText()?.let {
            NUMBER.findAll(it).lastOrNull()?.value?.replace(",", "")?.replace(".", "")?.toIntOrNull()
        }
    }

    fun openDelete(cameraId: String, touch: Boolean = false) {
        val button = cameraRow(cameraId).getByRole(
            AriaRole.BUTTON, Locator.GetByRoleOptions().setName(DELETE_CAMERA),
        )
        button.scrollIntoViewIfNeeded()
        if (touch) button.tap() else button.click()
    }

    fun tableScrollsWithinContainer(): Boolean {
        val table = tables().first()
        if (!table.isVisible) return false
        return table.evaluate(
            """table => {
                for (let e=table.parentElement; e && e!==document.body; e=e.parentElement) {
                    if (/^(auto|scroll)$/.test(getComputedStyle(e).overflowX) && e.scrollWidth > e.clientWidth + 1) return true;
                }
                return false;
            }""",
        ) == true
    }

    private fun cameraRow(cameraId: String): Locator =
        page.getByRole(AriaRole.ROW, Page.GetByRoleOptions().setIncludeHidden(true)).filter(Locator.FilterOptions().setHas(
            page.getByText(cameraId, Page.GetByTextOptions().setExact(true))
                .or(page.getByRole(AriaRole.CELL, Page.GetByRoleOptions().setName(cameraId).setExact(true))),
        ))

    private fun tables(): Locator = page.getByRole(AriaRole.TABLE)

    fun dialogOpen(): Boolean = dialog().isVisible

    fun dialogBox(): BoundingBox? = boxOf(dialog())

    fun deleteStyle(): ButtonStyle = style(confirmButton())

    fun cancelStyle(): ButtonStyle = style(cancelButton())

    fun actionPositions(): Pair<BoundingBox?, BoundingBox?> = boxOf(cancelButton()) to boxOf(confirmButton())

    fun cancelDelete() = cancelButton().click()

    private fun style(button: Locator): ButtonStyle {
        val icon = button.locator("svg").first()
        return ButtonStyle(
            colorOf(button, "background-color"), colorOf(button, "color"), colorOf(button, "border-top-color"),
            if (icon.isVisible) colorOf(icon, "color") else null,
        )
    }

    private fun dialog(): Locator = page.getByRole(AriaRole.DIALOG).or(page.getByRole(AriaRole.ALERTDIALOG))

    private fun confirmButton(): Locator = dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(DELETE_CAMERA))

    private fun cancelButton(): Locator =
        dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Cancel").setExact(true))

    companion object {
        const val PATH = "/camera-management"
        private const val TITLE_EN = "Camera Management"
        const val TITLE_VI = "Quản lý camera"
        const val DELETE_TITLE = "Xoá camera này?"
        private const val TOTAL_LABEL = "Tổng camera"
        private const val TOTAL_LABEL_EN = "Total Cameras"
        private val CAMERA_HEADER = Pattern.compile("^Camera$", Pattern.CASE_INSENSITIVE)
        private val ERROR_ALERT = Pattern.compile("\\b(?:error|failed|unable|could not|denied|forbidden)\\b", Pattern.CASE_INSENSITIVE)
        private val CAMERA_LOAD_ERROR = Pattern.compile(
            "(?:failed|unable|could not) to (?:load|fetch) (?:the )?cameras?|error (?:loading|fetching) (?:the )?cameras?",
            Pattern.CASE_INSENSITIVE,
        )
        private val DELETE_CAMERA = Pattern.compile("^(?:(?:Xoá|Xóa) camera|(?:Delete|Remove)(?: Camera)?)$", Pattern.CASE_INSENSITIVE)
        private val CAMERA_COUNT = Pattern.compile("""^(?:[\d,.]+\s*/\s*)?[\d,.]+\s+camera(?:s)?$""", Pattern.CASE_INSENSITIVE)
        private val NUMBER = Regex("""\d[\d,.]*""")
    }
}
