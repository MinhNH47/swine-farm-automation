package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.DomProbe
import java.util.regex.Pattern

/** Trang Camera Management (`/camera-management`): ô số liệu, bảng camera, hộp xác nhận xóa. */
class CameraManagementPage(tab: Page? = null) : BasePage(tab) {

    /** Màu nền, chữ, viền của 1 nút. */
    data class ButtonStyle(val background: CssColor.Rgba, val color: CssColor.Rgba, val border: CssColor.Rgba, val iconColor: CssColor.Rgba?)

    fun open(): CameraManagementPage {
        navigate(PATH)
        return this
    }

    // ── Ô số liệu, bảng ───────────────────────────────────────────────────────

    /** Số ở ô số liệu có nhãn [label] (mặc định "Total Cameras"); null khi không thấy. */
    fun boxNumber(label: String = TOTAL_CAMERAS): Int? {
        val l = page.locator("main").getByText(label, Locator.GetByTextOptions().setExact(true)).first()
        return if (l.count() > 0) DomProbe.numberNear(l) else null
    }

    /** Chờ bảng có dòng chứa [text]; false khi hết giờ. */
    fun hasRow(text: String, timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(row(text), timeoutMs)

    // ── Nút đầu trang ─────────────────────────────────────────────────────────

    fun refreshAllStyle(): ButtonStyle = styleOf(refreshAllButton())

    fun addCameraStyle(): ButtonStyle = styleOf(addCameraButton())

    // ── Hộp xác nhận xóa ──────────────────────────────────────────────────────

    /** Bấm icon thùng rác ở dòng chứa [text]. Chỉ mở hộp xác nhận, chưa xóa. */
    fun clickDelete(text: String) {
        deleteIcon(row(text)).click()
    }

    fun waitForDeleteDialog(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(dialog(), timeoutMs)

    fun isDeleteDialogOpen(): Boolean = dialog().let { it.count() > 0 && it.isVisible }

    fun waitDeleteDialogClosed(timeoutMs: Number = 3_000): Boolean = waitUntil(timeoutMs) { !isDeleteDialogOpen() }

    fun deleteDialogBox(): BoundingBox? = boxOf(dialogPanel())

    fun confirmDeleteStyle(): ButtonStyle = styleOf(confirmDeleteButton())

    fun cancelStyle(): ButtonStyle = styleOf(cancelButton())

    fun confirmDeleteBox(): BoundingBox? = boxOf(confirmDeleteButton())

    fun cancelBox(): BoundingBox? = boxOf(cancelButton())

    fun cancelDelete() {
        cancelButton().click()
    }

    // ── Nội bộ ────────────────────────────────────────────────────────────────

    private fun styleOf(button: Locator): ButtonStyle {
        val icon = button.locator("svg").first()
        return ButtonStyle(
            background = colorOf(button, "background-color"),
            color = colorOf(button, "color"),
            border = colorOf(button, "border-top-color"),
            iconColor = if (icon.count() > 0) colorOf(icon, "color") else null,
        )
    }

    // ── Locator (giả định theo TC, kiểm lại khi chạy lần đầu) ─────────────────

    private fun row(text: String): Locator =
        page.getByRole(AriaRole.ROW).filter(Locator.FilterOptions().setHasText(text)).first()

    /** Thùng rác: nút có tên delete / xóa, không có thì nút cuối của dòng. */
    private fun deleteIcon(row: Locator): Locator {
        val named = row.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(DELETE_NAME))
        return if (named.count() > 0) named.first() else row.getByRole(AriaRole.BUTTON).last()
    }

    private fun refreshAllButton(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(REFRESH_ALL).setExact(true)).first()

    /** Nút thêm camera (icon +) ở góc phải đầu trang: tên add / thêm camera. */
    private fun addCameraButton(): Locator =
        page.locator("main").getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(ADD_NAME)).first()

    private fun dialog(): Locator = page.getByRole(AriaRole.DIALOG).or(page.getByRole(AriaRole.ALERTDIALOG)).first()

    /** Khung hộp nhìn thấy: khối nhỏ nhất trong dialog chứa cả 2 nút. */
    private fun dialogPanel(): Locator =
        DomProbe.mark(
            dialog(),
            """d => { const btns = [...d.querySelectorAll('button')].filter(vis); if (btns.length < 2) return d;
                      let c = btns[0].parentElement; while (c && c !== d && !btns.every(b => c.contains(b))) c = c.parentElement;
                      for (let n = c; n && n !== d.parentElement; n = n.parentElement) {
                        const bg = getComputedStyle(n).backgroundColor;
                        if (bg && bg !== 'transparent' && !/rgba\(.*,\s*0\)$/.test(bg)) return n;
                      }
                      return d; }""",
        ) ?: dialog()

    private fun confirmDeleteButton(): Locator =
        dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(DELETE_NAME)).last()

    private fun cancelButton(): Locator =
        dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(CANCEL_NAME)).first()

    companion object {
        const val PATH = "/camera-management"
        const val TOTAL_CAMERAS = "Total Cameras"
        const val REFRESH_ALL = "Refresh All"
        private val DELETE_NAME: Pattern = Pattern.compile("delete|remove|xóa|xoá", Pattern.CASE_INSENSITIVE)
        private val CANCEL_NAME: Pattern = Pattern.compile("^(cancel|hủy|huỷ)$", Pattern.CASE_INSENSITIVE)
        private val ADD_NAME: Pattern = Pattern.compile("add|thêm", Pattern.CASE_INSENSITIVE)
    }
}
