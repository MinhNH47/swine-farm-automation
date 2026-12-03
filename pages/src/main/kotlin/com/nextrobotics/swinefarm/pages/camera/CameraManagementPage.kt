package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import java.util.regex.Pattern

class CameraManagementPage : BasePage() {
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

    fun total(): Int? {
        val label = page.getByText(TOTAL_LABEL, Page.GetByTextOptions().setExact(true))
        if (!label.isVisible) return null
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
        val table = page.getByRole(AriaRole.TABLE).first()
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
            page.getByText(cameraId, Page.GetByTextOptions().setExact(true)),
        ))

    companion object {
        const val PATH = "/camera-management"
        const val TITLE_VI = "Quản lý camera"
        const val DELETE_TITLE = "Xoá camera này?"
        private const val TOTAL_LABEL = "Tổng camera"
        private val DELETE_CAMERA = Pattern.compile("^(Xoá|Xóa) camera$", Pattern.CASE_INSENSITIVE)
        private val CAMERA_COUNT = Pattern.compile("""^(?:[\d,.]+\s*/\s*)?[\d,.]+\s+camera(?:s)?$""", Pattern.CASE_INSENSITIVE)
        private val NUMBER = Regex("""\d[\d,.]*""")
    }
}
