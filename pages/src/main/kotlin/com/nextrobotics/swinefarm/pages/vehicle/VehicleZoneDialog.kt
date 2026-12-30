package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.MouseButton
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.FieldError
import com.nextrobotics.swinefarm.pages.common.PanelPage
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.util.regex.Pattern

/** Hộp Draw zone. Tọa độ điểm tính theo phần trăm khung hình (0–100). Vị trí hộp, lớp phủ đọc bằng `ConfirmDialogPage`. */
class VehicleZoneDialog(tab: Page? = null) : PanelPage(tab) {

    /** Bốn nút loại vùng theo thứ tự hiển thị. */
    enum class Type { VEHICLE, WASH, DISINFECTION, ISOLATION }

    data class Shape(val stroke: CssColor.Rgba, val labelBackground: CssColor.Rgba?)

    fun title(): String = dialog().getByRole(AriaRole.HEADING).first().innerText().trim()

    fun lines(): List<String> = dialog().visibleLines()

    fun hasCloseButton(): Boolean = closeButton().isVisible

    fun typeNames(): List<String> = typeButtons().allInnerTexts().map(String::trim)

    /** Màu chấm của các nút loại vùng, theo thứ tự hiển thị. */
    fun typeDots(): List<CssColor.Rgba> = typeButtons().all().map { colorOf(it.locator("span[class*='rounded-full']").first(), "background-color") }

    fun chooseType(type: Type) = press(typeButtons().nth(type.ordinal))

    /** Thêm vùng thuật toán bằng nút dấu cộng; false khi nút không hiện hoặc đang khóa. */
    fun addAlgorithmZone(): Boolean {
        val button = dialog().button(ADD).first()
        if (!button.isVisible || !button.isEnabled) return false
        button.click()
        return true
    }

    fun toolNames(): List<String> = listOf(NEW_FRAME, UNDO, CLOSE_SHAPE).mapNotNull { name ->
        dialog().button(name).first().takeIf { it.isVisible }?.innerText()?.trim()
    }

    fun undoLastPoint() = dialog().button(UNDO).first().click()

    fun save(): ControlState? = stateOf(saveButton())

    fun cancelState(): ControlState? = stateOf(cancelButton())

    fun pressSave() = press(saveButton())

    fun cancel() = cancelButton().first().click()

    fun closeByX() = closeButton().click()

    // ── Vẽ ────────────────────────────────────────────────────────────────────

    fun addPoint(x: Double, y: Double) = point(x, y).let { (left, top) -> page.mouse().click(left, top) }

    /** Khép vùng bằng cách bấm đỉnh đầu, là đỉnh thứ [firstVertex] trong mọi đỉnh đang hiện. */
    fun closeShapeAt(firstVertex: Int) = vertices().nth(firstVertex).click(Locator.ClickOptions().setForce(true))

    /** Vẽ rồi khép một vùng qua các [points]. */
    fun draw(points: List<Pair<Double, Double>>) {
        points.forEach { (x, y) ->
            val before = vertexCount()
            addPoint(x, y)
            waitUntil(DRAW_WINDOW) { vertexCount() > before }
        }
        dialog().button(CLOSE_SHAPE).first().click()
    }

    fun vertexCount(): Int = vertices().count()

    fun vertexColor(index: Int): CssColor.Rgba = colorOf(vertices().nth(index), "fill")

    fun vertexBox(index: Int): BoundingBox? = boxOf(vertices().nth(index))

    fun dragVertex(index: Int, dx: Double, dy: Double) {
        val box = vertexBox(index) ?: error("Không thấy đỉnh ${index + 1} của vùng")
        val x = box.x + box.width / 2
        val y = box.y + box.height / 2
        page.mouse().move(x, y)
        page.mouse().down()
        page.mouse().move(x + dx, y + dy, com.microsoft.playwright.Mouse.MoveOptions().setSteps(5))
        page.mouse().up()
    }

    fun removeVertex(index: Int) =
        vertices().nth(index).click(Locator.ClickOptions().setButton(MouseButton.RIGHT).setForce(true))

    fun shapeCount(): Int = canvas().locator("polygon").count()

    fun shapeStrokes(): List<CssColor.Rgba> = CssColor.all(canvas().locator("polygon"), "stroke")

    fun shapes(): List<Shape> = canvas().locator("polygon").all().map { shape ->
        val label = shape.locator("xpath=following-sibling::*[self::rect or self::g//rect][1]")
        Shape(colorOf(shape, "stroke"), if (label.count() > 0) colorOf(label.first(), "fill") else null)
    }

    // ── Danh sách vùng ────────────────────────────────────────────────────────

    /** Chữ mỗi dòng trong danh sách vùng, gồm loại vùng và số điểm. */
    fun zoneRows(): List<String> = zoneRowLocators().map { it.visibleLines().joinToString(" ") }

    fun zoneCount(): Int = trashButtons().count()

    fun zoneName(index: Int): String = nameInput(index).inputValue()

    fun typeZoneName(index: Int, name: String) = typeInto(nameInput(index), name)

    fun zoneNameError(index: Int): FieldError? = errorOf(nameInput(index))

    fun deleteZone(index: Int) = trashButtons().nth(index).click()

    fun deleteAllZones() {
        while (trashButtons().first().isVisible) {
            val before = zoneCount()
            deleteZone(0)
            if (!waitUntil(DRAW_WINDOW) { zoneCount() < before }) return
        }
    }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun dialog(): Locator = page.locator("[role=dialog]:visible, div.fixed.inset-0:visible").last()

    private fun closeButton(): Locator = dialog().locator("button:has(svg.lucide-x)").first()

    private fun typeButtons(): Locator = dialog().locator("button:has(span[class*='rounded-full']):visible")

    private fun canvas(): Locator = dialog().locator("svg:not([class*='lucide']):visible").first()

    private fun vertices(): Locator = canvas().locator("circle:visible")

    private fun trashButtons(): Locator = dialog().locator("button:has(svg[class*='lucide-trash']):visible")

    private fun zoneRowLocators(): List<Locator> =
        trashButtons().all().map { it.locator("xpath=ancestor::*[.//input][1]") }

    private fun nameInput(index: Int): Locator = zoneRowLocators()[index].locator("input").first()

    private fun saveButton(): Locator = dialog().button(exactly("Save", "Lưu"))

    private fun cancelButton(): Locator = dialog().button(exactly("Cancel", "Hủy", "Huỷ"))

    private fun point(x: Double, y: Double): Pair<Double, Double> {
        val box = boxOf(canvas()) ?: error("Không thấy khung vẽ vùng")
        return (box.x + box.width * x / 100) to (box.y + box.height * y / 100)
    }

    private companion object {
        const val DRAW_WINDOW = 2_000
        val ADD: Pattern = Pattern.compile("^\\s*\\+?\\s*(Add zone|Thêm vùng)", Pattern.CASE_INSENSITIVE)
        val NEW_FRAME: Pattern = Pattern.compile("new frame|refresh frame|Lấy khung mới", Pattern.CASE_INSENSITIVE)
        val UNDO: Pattern = Pattern.compile("last (point|vertex)|Bỏ đỉnh cuối", Pattern.CASE_INSENSITIVE)
        val CLOSE_SHAPE: Pattern = Pattern.compile("close (zone|shape|polygon)|Khép vùng", Pattern.CASE_INSENSITIVE)
    }
}
