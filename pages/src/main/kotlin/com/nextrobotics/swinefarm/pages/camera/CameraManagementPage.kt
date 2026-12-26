package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TextMatch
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

    enum class Column { CAMERA, ZONE, ADDRESS, VENDOR, AUTH, STATUS, EDGE, AI, PIPELINE, ACTIONS }
    enum class Filter { ZONE, TYPE, STATUS }

    data class TextStyle(val size: Double?, val font: String, val color: CssColor.Rgba)
    data class Control(val text: String, val icon: String?, val box: BoundingBox?, val style: ButtonStyle)
    data class Metric(val label: String, val value: Int?, val icon: String?, val box: BoundingBox?, val color: CssColor.Rgba)
    data class Header(val text: String, val uppercase: Boolean, val color: CssColor.Rgba)
    data class TableCount(val filtered: Int, val total: Int)
    data class RowStatus(val label: String, val icon: String?, val iconColor: CssColor.Rgba?, val textColor: CssColor.Rgba)
    data class Badge(val label: String, val style: ButtonStyle)
    data class RowDetails(
        val name: String?, val id: String?, val cameraIcon: String?, val nameStyle: TextStyle?, val idStyle: TextStyle?,
        val nameBox: BoundingBox?, val idBox: BoundingBox?, val zone: String?, val location: String?,
        val zoneBox: BoundingBox?, val locationBox: BoundingBox?, val address: String?, val channel: String?,
        val ipColor: CssColor.Rgba?, val portColor: CssColor.Rgba?, val vendor: String,
    )

    fun waitForTitle(title: String, timeoutMs: Number): Boolean = appears(heading(title), timeoutMs)

    fun subtitle(title: String): String? = visibleText(heading(title).locator("xpath=following-sibling::p[1]"))

    fun headingBox(title: String): BoundingBox? = boxOf(heading(title))

    fun headerControls(): List<Control> = heading(TITLE_EN).or(heading(TITLE_VI))
        .locator("xpath=ancestor::*[.//button][1]").locator("button:visible").all()
        .map(::control)

    fun metrics(): List<Metric> = content().locator("h2:visible").all().map { value ->
        val card = value.locator("xpath=..")
        Metric(
            card.locator("p").first().innerText().trim(), value.innerText().trim().toIntOrNull(),
            iconName(card), boxOf(card), colorOf(value, "color"),
        )
    }

    fun tableHeaders(): List<Header> = tables().first().getByRole(AriaRole.COLUMNHEADER).all().map { header ->
        val text = header.innerText().trim()
        val uppercase = header.evaluate("e => getComputedStyle(e).textTransform === 'uppercase'") == true ||
            text == header.textContent().trim().uppercase()
        Header(text, uppercase, colorOf(header, "color"))
    }

    fun filterCount(): Int = filters().count()

    fun filterValue(filter: Filter): String? = dropdown(filter).locator("option:checked").allTextContents().singleOrNull()?.trim()

    fun filterOptions(filter: Filter): List<String> = dropdown(filter).locator("option").allTextContents().map(String::trim)

    fun selectFilter(filter: Filter, label: String) = dropdown(filter).selectOption(SelectOption().setLabel(label))

    fun resetControl(): Control? = resetButton().takeIf { it.isVisible }?.let(::control)

    fun resetFilters() = resetButton().click()

    fun hasSearchControl(): Boolean = content().locator("input:visible").first().isVisible ||
        content().getByRole(AriaRole.SEARCHBOX).first().isVisible ||
        content().getByRole(AriaRole.TEXTBOX).first().isVisible

    fun hasExportControl(): Boolean = content().getByRole(
        AriaRole.BUTTON, Locator.GetByRoleOptions().setName(EXPORT_CONTROL),
    ).first().isVisible

    fun tableCount(): TableCount? {
        val text = visibleText(content().getByText(CAMERA_COUNT, Locator.GetByTextOptions().setExact(true)).first())
        val count = text?.replace(",", "")?.replace(".", "")?.let { FILTER_COUNT.matchEntire(it) } ?: return null
        val filtered = count.groupValues[1].toIntOrNull() ?: return null
        val total = count.groupValues[2].toIntOrNull() ?: return null
        return TableCount(filtered, total)
    }

    fun visibleRowIds(): List<String?> = tableRows().all().map { row ->
        visibleText(cell(row, Column.CAMERA).locator(":scope > div > div > div").nth(1))
    }

    fun visibleCameraRow(id: String): List<String> = cameraRow(id).locator("td:visible").allInnerTexts()

    fun columnText(column: Column): List<String> = tableRows().all().map { cell(it, column).innerText().trim() }

    fun cameraCell(id: String, column: Column): String? = visibleText(cell(cameraRow(id), column))

    fun cameraCellColor(id: String, column: Column): CssColor.Rgba? =
        cell(cameraRow(id), column).locator("span").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun authBadge(id: String): Badge? = cell(cameraRow(id), Column.AUTH).locator("span").first().takeIf { it.isVisible }
        ?.let(::badge)

    fun aiBadges(id: String): List<Badge> = cell(cameraRow(id), Column.AI).locator("span:visible").all()
        .filter { it.evaluate("e => getComputedStyle(e).borderTopStyle !== 'none' && parseFloat(getComputedStyle(e).borderTopWidth) > 0") == true }
        .map(::badge)

    fun rowStatus(id: String): RowStatus? {
        val cell = cell(cameraRow(id), Column.STATUS)
        val label = cell.locator("span").first()
        if (!label.isVisible) return null
        val icon = cell.locator("svg").first()
        return RowStatus(
            label.innerText().trim(), iconName(cell), icon.takeIf { it.isVisible }?.let { colorOf(it, "color") },
            colorOf(label, "color"),
        )
    }

    fun rowDetails(id: String): RowDetails? {
        val row = cameraRow(id)
        if (!row.isVisible) return null
        val identity = cell(row, Column.CAMERA)
        val name = identity.locator(":scope > div > div > div").nth(0)
        val code = identity.locator(":scope > div > div > div").nth(1)
        val zone = cell(row, Column.ZONE).locator("div").nth(0)
        val location = cell(row, Column.ZONE).locator("div").nth(1)
        val addressCell = cell(row, Column.ADDRESS)
        val address = addressCell.locator("span").first()
        val port = address.locator("span").first()
        val addressText = visibleText(addressCell).orEmpty()
        val addressValue = ADDRESS_WITH_PORT.find(addressText)?.value ?: visibleText(address)
        val channel = addressText.removePrefix(addressValue.orEmpty()).trim().takeIf(String::isNotBlank)
        return RowDetails(
            visibleText(name), visibleText(code), iconName(identity), textStyle(name), textStyle(code), visibleBox(name), visibleBox(code),
            visibleText(zone), visibleText(location), visibleBox(zone), visibleBox(location), addressValue, channel,
            address.takeIf { it.isVisible }?.let { colorOf(it, "color") }, port.takeIf { it.isVisible }?.let { colorOf(it, "color") },
            cell(row, Column.VENDOR).innerText().trim(),
        )
    }

    fun translatableLabels(edgeNames: Set<String>, modelNames: Set<String>): List<String> = buildList {
        addAll(headerControls().map { it.text })
        addAll(metrics().map { it.label })
        addAll(tableHeaders().map { it.text })
        addAll(filterOptions(Filter.ZONE).take(1))
        addAll(filterOptions(Filter.TYPE))
        addAll(filterOptions(Filter.STATUS))
        addAll(listOfNotNull(resetControl()?.text, subtitle(TITLE_VI), visibleText(heading(TITLE_VI))))
        addAll(columnText(Column.AUTH))
        addAll(columnText(Column.STATUS))
        addAll(columnText(Column.EDGE).filterNot { it in edgeNames })
        addAll(columnText(Column.AI).flatMap(String::lines).filterNot { it in modelNames })
        addAll(columnText(Column.PIPELINE).flatMap(String::lines))
        addAll(content().locator("button:visible").all().flatMap { button ->
            listOfNotNull(visibleText(button), button.getAttribute("title"), button.getAttribute("aria-label"))
        })
    }

    fun pageText(): String = content().innerText()

    fun detailValues(): List<String> = dialog().locator("dd:visible").allInnerTexts().map(String::trim)
    fun closeBox(): BoundingBox? = visibleBox(closeIcon())
    private fun closeIcon() = dialog().locator("button:has(svg.lucide-x)")

    private fun pipeline(id: String) = cell(cameraRow(id), Column.PIPELINE)
    enum class PipelineAction(val icon: String) {
        START("lucide-play"), STOP("lucide-square"), RESTART("lucide-refresh-cw"),
    }

    data class PipelineTarget(val id: String, val service: String, val inventory: Set<String>) {
        init { require(service in inventory) { "Service phải có trong danh sách của chính camera fixture" } }
    }

    fun serviceHasStatus(target: PipelineTarget, label: String): Boolean = serviceRow(target, label) != null

    fun serviceActions(target: PipelineTarget, label: String): Set<PipelineAction> {
        val row = serviceRow(target, label) ?: return emptySet()
        return PipelineAction.entries.filter { serviceButton(row, it).count() == 1 }.toSet()
    }

    fun actOnService(target: PipelineTarget, label: String, action: PipelineAction) {
        uniqueServiceButton(target, label, action).click(Locator.ClickOptions().setTimeout(5_000.0))
    }

    fun tryServiceAction(target: PipelineTarget, label: String, action: PipelineAction) {
        val button = uniqueServiceButton(target, label, action)
        if (button.isEnabled) button.click(Locator.ClickOptions().setTimeout(5_000.0))
    }

    /** Bấm vào nút kể cả khi nút đang khóa, để kiểm web không nhận lệnh. */
    fun forceServiceAction(target: PipelineTarget, label: String, action: PipelineAction) =
        uniqueServiceButton(target, label, action).click(Locator.ClickOptions().setForce(true))

    fun serviceActionEnabled(target: PipelineTarget, label: String, action: PipelineAction): Boolean =
        uniqueServiceButton(target, label, action).isEnabled

    /** Gỡ thuộc tính khóa của nút trên DOM, như sửa ở tab Elements của trình duyệt. */
    fun unlockServiceAction(target: PipelineTarget, label: String, action: PipelineAction) {
        uniqueServiceButton(target, label, action)
            .evaluate("e => { e.removeAttribute('disabled'); e.removeAttribute('aria-disabled'); }")
    }

    private fun uniqueServiceButton(target: PipelineTarget, label: String, action: PipelineAction): Locator {
        val row = checkNotNull(serviceRow(target, label)) { "Không xác định duy nhất hàng service mục tiêu" }
        val button = serviceButton(row, action)
        check(button.count() == 1) { "Không xác định duy nhất nút thao tác service mục tiêu" }
        return button
    }

    private fun serviceRow(target: PipelineTarget, label: String): Locator? {
        val pipeline = cell(cameraIdRow(target.id), Column.PIPELINE)
        val name = pipeline.getByText(target.service, Locator.GetByTextOptions().setExact(true))
            .filter(Locator.FilterOptions().setVisible(true))
        if (name.count() != 1) return null
        val row = name.locator("xpath=ancestor::*[ancestor::td]").all().asReversed().firstOrNull { candidate ->
            candidate.getByText(label, Locator.GetByTextOptions().setExact(true))
                .filter(Locator.FilterOptions().setVisible(true)).count() == 1
        } ?: return null
        var scoped = row.filter(Locator.FilterOptions()
            .setHas(page.getByText(target.service, Page.GetByTextOptions().setExact(true)))
            .setVisible(true))
        for (other in target.inventory - target.service) {
            scoped = scoped.filter(Locator.FilterOptions()
                .setHasNot(page.getByText(other, Page.GetByTextOptions().setExact(true))))
        }
        return scoped.takeIf { it.count() == 1 }
    }

    private fun serviceButton(row: Locator, action: PipelineAction): Locator =
        row.locator("button:visible:has(svg." + action.icon + ")")

    fun tryAdd() {
        if (addButton().isEnabled) openAdd()
    }

    /** Bấm vào nút thêm kể cả khi nút đang khóa. */
    fun forceAdd() = addButton().click(Locator.ClickOptions().setForce(true))

    fun tryEdit(id: String) {
        if (editByIdButton(id).isEnabled) openEditById(id)
    }

    fun openEditById(id: String) = editByIdButton(id).click()
    fun openDeleteById(id: String) = actionCellById(id).locator("button:has(svg[class*='lucide-trash'])").click()

    private fun editByIdButton(id: String) = actionCellById(id).locator("button:has(svg[class*='lucide-settings'])")
    private fun actionCellById(id: String) = cell(cameraIdRow(id), Column.ACTIONS)

    private fun cameraIdRow(id: String): Locator = tableRows().filter(
        Locator.FilterOptions().setHas(page.locator("td:first-child > div > div > div:nth-child(2)")
            .filter(Locator.FilterOptions().setHasText(Pattern.compile("^" + TextMatch.escape(id) + "$")))),
    )

    fun addVisible(): Boolean = addButton().isVisible

    fun deleteVisibleInActions(): Boolean =
        tableRows().locator("td:last-child button:has(svg[class*='lucide-trash']):visible").first().isVisible

    fun pipelineControls(id: String) = pipeline(id).locator("button:visible").all().map(::iconName)
    fun pipelineBadges(id: String, label: String) = pipeline(id)
        .getByText(label, Locator.GetByTextOptions().setExact(true)).all().filter { it.isVisible }.map(::badge)

    fun clickEdgeDisplay() = edgeField().locator("label").click()

    private fun edgeField(): Locator = dialog().locator("label")
        .filter(Locator.FilterOptions().setHasText("Edge Device")).locator("..")

    fun edgeReadOnly(label: String): Boolean {
        val field = edgeField()
        return field.isVisible && !field.locator("select, [role=combobox], input:enabled:not([readonly])").first().isVisible &&
            (field.getByText(label, Locator.GetByTextOptions().setExact(true)).first().isVisible ||
                field.locator("input").first().let { it.isVisible && it.inputValue() == label })
    }

    fun actions(id: String): List<Control> =
        cell(cameraRow(id), Column.ACTIONS).locator("button:visible").all().map(::control)

    /** Icon các nút ở cột Actions, theo từng dòng của trang đang mở; null khi nút không có icon. */
    fun actionIcons(): List<List<String?>> =
        tableRows().all().map { row -> cell(row, Column.ACTIONS).locator("button:visible").all().map(::iconName) }

    fun openEdit(id: String) = editButton(id).click()

    private fun editButton(id: String) = cell(cameraRow(id), Column.ACTIONS)
        .locator("button:has(svg[class*='lucide-settings'])")

    fun editorId(): String? {
        val id = dialog().locator("label").filter(Locator.FilterOptions().setHasText("Camera ID"))
            .locator("..").locator("input")
        return if (id.isVisible) id.inputValue() else null
    }

    fun dialogText(): List<String> = dialog().innerText().lines().map(String::trim).filter(String::isNotEmpty)

    fun dialogFits(): Boolean = dialog().evaluate("""d => {
        const r = d.getBoundingClientRect();
        return r.left >= 0 && r.top >= 0 && r.right <= innerWidth + 1 && r.bottom <= innerHeight + 1 &&
            d.scrollWidth <= d.clientWidth + 1;
    }""") == true

    fun singleColumnEditor(): Boolean = dialog().evaluate("""d => {
        const fields = Array.from(d.querySelectorAll('input,select')).filter(e => e.offsetWidth > 0);
        const buttons = Array.from(d.querySelectorAll('button')).filter(e => e.offsetWidth > 0);
        return fields.length >= 2 && fields.every((e,i) => !i ||
            fields[i-1].getBoundingClientRect().bottom <= e.getBoundingClientRect().top + 1) &&
            buttons.length >= 2 && buttons.slice(-2).every(b => {
                const r = b.getBoundingClientRect();
                return b.contains(document.elementFromPoint(r.left+r.width/2,r.top+r.height/2));
            });
    }""") == true

    fun openDetails(id: String) = cameraRow(id).locator("button:has(svg.lucide-eye)").click()

    fun detailLabels(): List<String> = dialog().locator("dt:visible").allInnerTexts().map(String::trim)

    fun closeDetails() = closeIcon().click()

    fun dialogTitle(): String? = visibleText(dialog().getByRole(AriaRole.HEADING))

    fun deleteDialogMessage(): String? {
        val current = dialog()
        if (!current.isVisible) return null
        return current.evaluate(
            """el => {
                const descriptionId = el.getAttribute('aria-describedby');
                return (descriptionId ? document.getElementById(descriptionId) : el.querySelector('p'))?.innerText.trim() || null;
            }""",
        ) as String?
    }

    fun dialogButtons(): List<String> = dialog().getByRole(AriaRole.BUTTON).allInnerTexts().map(String::trim)

    private fun tableRows(): Locator = tables().first().locator("tbody tr:has(td:nth-child(2)):visible")

    private fun cell(row: Locator, column: Column): Locator = row.locator("td").nth(column.ordinal)

    private fun heading(title: String): Locator =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setLevel(1).setName(title).setExact(true))

    private fun content(): Locator = heading(TITLE_EN).or(heading(TITLE_VI))
        .locator("xpath=ancestor::*[.//table][1]")

    private fun filters(): Locator = content().locator("select:visible")

    private fun dropdown(filter: Filter): Locator = filters().nth(filter.ordinal)

    private fun resetButton(): Locator = filters().first().locator("xpath=ancestor::*[.//button][1]")
        .locator("button:visible").first()

    private fun control(button: Locator): Control =
        Control(button.innerText().trim(), iconName(button), boxOf(button), style(button))

    private fun badge(element: Locator): Badge = Badge(element.innerText().trim(), style(element))

    private fun iconName(parent: Locator): String? {
        val icon = parent.locator("svg").first()
        return icon.takeIf { it.isVisible }?.getAttribute("class")?.split(' ')
            ?.firstOrNull { it.startsWith("lucide-") }
    }

    private fun textStyle(locator: Locator): TextStyle? = locator.takeIf { it.isVisible }?.let {
        TextStyle(
            (it.evaluate("e => parseFloat(getComputedStyle(e).fontSize)") as? Number)?.toDouble(),
            it.evaluate("e => getComputedStyle(e).fontFamily").toString(), colorOf(it, "color"),
        )
    }

    private fun visibleBox(locator: Locator): BoundingBox? = locator.takeIf { it.isVisible }?.let(::boxOf)

    private fun visibleText(locator: Locator): String? = locator.takeIf { it.isVisible }?.innerText()?.trim()


    fun nextCameraPage(label: String): Boolean {
        val previous = visibleRowIds()
        val next = content().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true))
        if (!next.isVisible || !next.isEnabled) return false
        next.click()
        return waitUntil {
            val ids = visibleRowIds()
            ids.isNotEmpty() && ids.none { it.isNullOrBlank() } && ids != previous
        }
    }

    fun listedCameras(): List<ListedCamera> {
        val rows = page.locator("tbody tr:has(td:nth-child(2))")
        if (!appears(rows.first())) return emptyList()
        return rows.all().map { row ->
            val cells = row.locator("td")
            val identity = cells.nth(0).innerText().lineSequence().map(String::trim).filter(String::isNotBlank).toList()
            ListedCamera(identity.getOrNull(1), identity.firstOrNull(), cells.nth(1).innerText().lineSequence().first().trim())
        }
    }

    private fun refreshButton() = page.getByRole(
        AriaRole.BUTTON, Page.GetByRoleOptions().setName("Refresh All").setExact(true),
    )
    fun refreshStyle(): ButtonStyle = style(refreshButton())
    fun refreshAll() = refreshButton().click()

    fun openAdd() = addButton().click()

    fun addStyle(): ButtonStyle = style(addButton())

    /** Nút thêm bị khóa bằng `disabled`, `aria-disabled` hoặc bằng kiểu hiển thị không cho bấm. */
    fun addLocked(): Boolean = addButton().let { button ->
        !button.isEnabled || button.evaluate("b => { const s = getComputedStyle(b); return s.cursor === 'not-allowed' || s.pointerEvents === 'none' }") == true
    }

    private fun addButton(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(Pattern.compile("^(Add|Add Camera)$", Pattern.CASE_INSENSITIVE)))
            .or(page.locator("button:has(svg.lucide-plus)").and(page.getByRole(AriaRole.BUTTON)))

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

    fun tableScrollsWithinContainer(exercise: Boolean = false): Boolean {
        val table = tables().first()
        if (!table.isVisible) return false
        return table.evaluate(
            """(table, exercise) => {
                for (let e=table.parentElement; e && e!==document.body; e=e.parentElement) {
                    if (/^(auto|scroll)$/.test(getComputedStyle(e).overflowX) && e.scrollWidth > e.clientWidth + 1) {
                        if (!exercise) return true;
                        const from = e.scrollLeft, pageX = window.scrollX;
                        e.scrollLeft = e.scrollWidth;
                        const scrolled = e.scrollLeft !== from && window.scrollX === pageX;
                        e.scrollLeft = from;
                        return scrolled;
                    }
                }
                return false;
            }""",
            exercise,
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

    fun actionPositions(): Pair<BoundingBox?, BoundingBox?> = boxOf(cancelButton()) to boxOf(confirmButton())

    fun confirmDelete() = confirmButton().click()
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
        dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(CANCEL))

    companion object {
        const val PATH = "/camera-management"
        const val PAGE_SIZE = 50
        const val TITLE_EN = "Camera Management"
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
        private val CAMERA_COUNT = Pattern.compile("""^(?:[\d,.]+\s*/\s*[\d,.]+(?:\s+cameras?)?|[\d,.]+\s+cameras?)$""", Pattern.CASE_INSENSITIVE)
        private val CANCEL = Pattern.compile("^(?:Cancel|Hủy)$")
        private val FILTER_COUNT = Regex("""(\d+)\s*/\s*(\d+)(?:\s+cameras?)?""", RegexOption.IGNORE_CASE)
        private val ADDRESS_WITH_PORT = Regex("""^(?:\[[^\]]+]|[^:\s]+):\d+""")
        private val EXPORT_CONTROL = Pattern.compile("Export|Download|[Xx]uất|[Tt]ải xuống", Pattern.CASE_INSENSITIVE)
        private val NUMBER = Regex("""\d[\d,.]*""")
    }
}
