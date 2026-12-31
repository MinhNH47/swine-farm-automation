package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.FieldError
import com.nextrobotics.swinefarm.pages.common.Frame
import com.nextrobotics.swinefarm.pages.common.PanelPage
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.util.regex.Pattern

/** Tab Vehicle Verification: thiết lập cổng, pipeline, xem trực tiếp, kết quả biển số, giám sát 3 bước, kết quả gần đây. */
class VehicleGatePage(tab: Page? = null) : PanelPage(tab) {

    enum class Panel(val en: String, val vi: String) {
        SETUP("Vehicle Gate Setup", "Thiết lập cổng xe"),
        PLATE("License Plate Result", "Kết quả biển số xe"),
        LIVE("Live Gate Monitoring", "Giám sát cổng trực tiếp"),
        RECENT("Recent results", "Kết quả gần đây"),
    }

    enum class Duration(internal val label: Pattern) {
        DISINFECTION(exactly("Required disinfection time", "Thời gian khử trùng bắt buộc")),
        ISOLATION(Pattern.compile("^\\s*(Required (isolation|quarantine) time|Thời gian cách ly( yêu cầu| bắt buộc)?)\\s*$", Pattern.CASE_INSENSITIVE)),
    }

    enum class Step(internal val label: Pattern) {
        PREWASH(Pattern.compile("^\\s*(\\d[.)]?\\s*)?(Pre-?wash(ing)?|Rửa sơ bộ)\\s*$", Pattern.CASE_INSENSITIVE)),
        DISINFECTION(Pattern.compile("^\\s*(\\d[.)]?\\s*)?(Disinfection|Khử trùng)\\s*$", Pattern.CASE_INSENSITIVE)),
        ISOLATION(Pattern.compile("^\\s*(\\d[.)]?\\s*)?(Isolation|Quarantine|Cách ly)\\s*$", Pattern.CASE_INSENSITIVE)),
    }

    data class CameraRow(val lines: List<String>, val checked: Boolean, val canDraw: Boolean)
    data class DurationBlock(
        val lines: List<String>, val value: String, val paint: Paint, val iconColor: CssColor.Rgba,
        val editable: Boolean, val save: ControlState?, val useDefault: ControlState?, val error: FieldError?,
    )
    data class PerCamera(val lines: List<String>, val dot: CssColor.Rgba, val status: CssColor.Rgba?)
    data class LiveTile(
        val lines: List<String>, val box: BoundingBox?, val dot: CssColor.Rgba?,
        val zoneDashed: Boolean, val zoneStroke: CssColor.Rgba?, val zoneLabel: Paint?,
    )
    data class StepState(val lines: List<String>, val colors: Map<String, CssColor.Rgba>)
    data class RecentRow(val lines: List<String>, val hasImage: Boolean, val badge: String, val badgePaint: Paint)
    data class Refresh(val areaId: String?, val status: Int)

    // ── Khối ──────────────────────────────────────────────────────────────────

    fun waitForPanel(panel: Panel, timeoutMs: Number): Boolean = appears(title(panel), timeoutMs)

    fun panelBox(panel: Panel): BoundingBox? = boxOf(panel(panel))

    fun panelLines(panel: Panel): List<String> = linesOf(panel(panel))

    fun hasTitle(panel: Panel, text: String): Boolean = title(panel).let { it.isVisible && it.innerText().trim() == text }

    fun clippedTexts(): List<String> = Panel.entries.flatMap { clippedTexts(panel(it)) }

    // ── Khu vực, camera ───────────────────────────────────────────────────────

    fun hasZoneLabel(text: String): Boolean = setup().getByText(label(text)).first().isVisible

    fun selectedZone(): String = zoneSelect().locator("option:checked").innerText().trim()

    fun zoneIsUnset(): Boolean = zoneSelect().inputValue().isEmpty()

    fun zoneCanBeChanged(): Boolean = zoneSelect().isEnabled

    fun chooseZone(zone: String) {
        zoneSelect().selectOption(SelectOption().setLabel(zone))
    }

    fun clearZone() {
        zoneSelect().selectOption("")
    }

    fun cameraField(): ControlState? = stateOf(cameraFieldLocator())

    /** Khung gợi ý khi chưa chọn khu vực. */
    fun hint(): Frame? = setup().locator("div[class*='bg-gray-50']:visible").first().takeIf { it.isVisible }?.let(::frame)

    fun waitForCameras(count: Int): Boolean = waitUntil { drawButtons().count() == count }

    fun cameraCount(): Int = drawButtons().count()

    /** Danh sách camera có ô chọn vai trò theo bước hay không. */
    fun camerasOfferRole(): Boolean =
        drawButtons().locator("xpath=ancestor::*[.//input[@type='checkbox']][1]").locator("select").first().isVisible

    fun camera(code: String): CameraRow? {
        val row = cameraRow(code)
        if (!row.isVisible) return null
        return CameraRow(row.visibleLines(), checkbox(row).isChecked, row.button(DRAW).first().isEnabled)
    }

    fun selectedCameraCount(): Int =
        drawButtons().locator("xpath=ancestor::*[.//input[@type='checkbox']][1]").locator("input[type=checkbox]:checked").count()

    fun cameraLines(code: String): List<String> = linesOf(cameraRow(code))

    fun isTicked(code: String): Boolean = checkbox(cameraRow(code)).and(page.locator(":checked")).count() > 0

    fun setCamera(code: String, checked: Boolean) = checkbox(cameraRow(code)).setChecked(checked)

    /** Bấm ô tick mà không chờ trạng thái đổi: khi pipeline đang chạy web thêm hoặc gỡ camera trước. */
    fun pressCamera(code: String) = press(checkbox(cameraRow(code)))

    fun textColorInCamera(code: String, text: String): CssColor.Rgba? =
        cameraRow(code).getByText(text).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun selectAll() = selectAllLink().click()

    fun selectAllText(): String? = selectAllLink().takeIf { it.isVisible }?.innerText()?.trim()

    /** Các dòng chữ xám nằm dưới danh sách camera. */
    fun grayNotesBelowCameras(): List<String> {
        val bottom = boxOf(drawButtons().last())?.let { it.y + it.height } ?: return emptyList()
        return setup().locator("p:visible, span:visible").all()
            .filter { note -> (boxOf(note)?.y ?: 0.0) >= bottom && colorOf(note, "color").isGray }
            .map { it.innerText().trim() }.filter(String::isNotEmpty)
    }

    fun openZones(code: String) = cameraRow(code).button(DRAW).click()

    fun drawState(code: String): ControlState? = stateOf(cameraRow(code).button(DRAW))

    fun pressDraw(code: String) = press(cameraRow(code).button(DRAW))

    // ── Thời gian yêu cầu ─────────────────────────────────────────────────────

    fun duration(kind: Duration): DurationBlock? {
        val block = durationBlock(kind)
        if (!block.isVisible) return null
        val input = durationInput(kind)
        val icon = block.locator("svg").first()
        return DurationBlock(
            block.visibleLines(), input.inputValue(), paintOf(block), colorOf(icon, "color"),
            input.isEditable, stateOf(block.button(SAVE)), stateOf(block.button(USE_DEFAULT)), errorOf(input),
        )
    }

    fun durationLines(kind: Duration): List<String> = linesOf(durationBlock(kind))

    fun hasDurationValue(kind: Duration): Boolean = durationInput(kind).evaluateAll("es => es.some(e => e.value !== '')") == true

    fun canSaveDuration(kind: Duration): Boolean = isReady(durationBlock(kind).button(SAVE))

    fun canUseDefault(kind: Duration): Boolean = isReady(durationBlock(kind).button(USE_DEFAULT))

    fun typeDuration(kind: Duration, value: String) = typeInto(durationInput(kind), value)

    fun pressSaveDuration(kind: Duration) = press(durationBlock(kind).button(SAVE))

    fun pressDefaultDuration(kind: Duration) = press(durationBlock(kind).button(USE_DEFAULT))

    // ── Pipeline ──────────────────────────────────────────────────────────────

    fun startZone(): ControlState? = stateOf(zoneButton(START_ZONE))

    fun stopZone(): ControlState? = stateOf(zoneButton(STOP_ZONE))

    fun canStart(): Boolean = isReady(zoneButton(START_ZONE))

    fun canStop(): Boolean = isReady(zoneButton(STOP_ZONE))

    fun stopText(): String? = textOf(zoneButton(STOP_ZONE))

    fun pressStartZone() = press(zoneButton(START_ZONE))

    fun pressStopZone() = press(zoneButton(STOP_ZONE))

    /** Khung xanh báo pipeline đang chạy; null khi không có. */
    fun runningFrame(): Frame? = running().takeIf { it.isVisible }?.let(::frame)

    /** Khung xanh có đang hiện không. Hỏi bằng một lệnh nên dùng được lúc chờ khung mất, khi [runningFrame] có thể đọc dở. */
    fun showsRunning(): Boolean = running().isVisible

    /** Khung xanh đang hiện và ghi mã của mọi [codes]. */
    fun showsRunning(vararg codes: String): Boolean = codes.fold(running()) { frame, code -> frame.filter(havingText(code)) }.isVisible

    fun setupLines(): List<String> = setup().visibleLines()

    fun hasPerCameraSection(): Boolean = perCameraTitle().isVisible

    fun perCamera(code: String): PerCamera? {
        val row = perCameraRow(code)
        if (!row.isVisible) return null
        val status = row.getByText(RUNNING).first()
        return PerCamera(
            row.visibleLines(), colorOf(row.locator("span[class*='rounded-full']").first(), "background-color"),
            status.takeIf { it.isVisible }?.let { colorOf(it, "color") },
        )
    }

    /** Mục Per camera còn dòng của [code] và dòng đó không có nút tắt. */
    fun listsStopped(code: String): Boolean = perCameraRow(code)
        .filter(Locator.FilterOptions().setHasNot(page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(STOP_CAMERA)))).isVisible

    fun perCameraButton(code: String): ControlState? = stateOf(perCameraRow(code).button(CAMERA_ACTION))

    fun pressPerCamera(code: String) = press(perCameraRow(code).button(CAMERA_ACTION))

    // ── Xem trực tiếp ─────────────────────────────────────────────────────────

    /** Chữ cùng hàng với tiêu đề khối, không gồm tiêu đề. */
    fun liveHeader(): String = title(Panel.LIVE).locator("xpath=ancestor::*[contains(@class,'justify-between')][1]")
        .visibleLines().filterNot { it == Panel.LIVE.en || it == Panel.LIVE.vi }.joinToString(" ")

    /** Khung tối khi chưa chọn camera. */
    fun idleFrame(): Frame? =
        live().locator("div[class*='bg-gray-900']:visible").first().takeIf { it.isVisible }?.let(::frame)

    /** Ô video của [code]. [codes] là các camera của khu vực, để không lấy nhầm khối chung của nhiều ô. */
    fun tile(code: String, codes: List<String>): LiveTile? {
        val tile = labelledTile(code, codes)
        if (!tile.isVisible) return null
        val zone = drawnZone(tile)
        val label = tile.getByText(exactly("Vehicle zone", "Vùng phương tiện")).first()
        val dot = tile.getByText(LIVE).first().locator("xpath=ancestor-or-self::*[.//span[contains(@class,'rounded-full')]][1]")
            .locator("span[class*='rounded-full']").first()
        val drawn = zone.isVisible
        return LiveTile(
            tile.visibleLines(), boxOf(tile), if (dot.isVisible) colorOf(dot, "background-color") else null,
            drawn && isDashed(zone), if (drawn) colorOf(zone, "stroke") else null, if (label.isVisible) paintOf(label) else null,
        )
    }

    fun showsTile(code: String, codes: List<String>): Boolean = labelledTile(code, codes).isVisible

    fun showsZone(code: String, codes: List<String>): Boolean = drawnZone(labelledTile(code, codes)).isVisible

    fun showsDashedZone(code: String, codes: List<String>): Boolean = isDashed(drawnZone(labelledTile(code, codes)))

    /** true khi ô của [code] có hình đang phát; [codes] như ở [tile]. */
    fun isPlaying(code: String, codes: List<String>): Boolean =
        tileWith(code, codes, having("video, img")).locator("video:visible, img:visible").evaluateAll(
            """media => {
                const videos = media.filter(e => e.tagName === 'VIDEO');
                return (videos.length ? videos : media).some(e => e.tagName === 'IMG' ? e.complete && e.naturalWidth > 0
                    : !e.paused && e.readyState >= 2 && e.videoWidth > 0);
            }""",
        ) == true

    // ── Kết quả biển số, giám sát 3 bước ──────────────────────────────────────

    fun plateShown(): Frame? = plateFrame().takeIf { it.isVisible }?.let(::frame)

    /** Chữ trong khung biển số; rỗng khi không có khung. */
    fun plateLines(): List<String> = linesOf(plateFrame())

    fun plateField(label: String): String? = valueAfter(panelLines(Panel.PLATE), label)

    fun showsPlateBadge(text: String): Boolean = plate().getByText(exactly(text)).first().isVisible

    fun plateTextColor(text: String): CssColor.Rgba? =
        plate().getByText(exactly(text)).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun hasSafetyPanel(): Boolean = safety().isVisible

    fun safetyBox(): BoundingBox? = boxOf(safety())

    fun step(step: Step): StepState? {
        val lines = stepLines(step)
        if (lines.isEmpty()) return null
        val texts = stepCard(step).locator("p:visible, span:visible, div:visible").filter(Locator.FilterOptions().setHasNot(page.locator("*")))
        return StepState(lines, CssColor.texts(texts).toMap())
    }

    /** Chữ của thẻ [step]; rỗng khi không có thẻ. */
    fun stepLines(step: Step): List<String> = linesOf(stepCard(step))

    fun stepValue(step: Step, label: String): String? = valueAfter(stepLines(step), label)

    /** Nhãn kết quả chung cùng hàng với [label]. */
    fun compliance(label: String): String? = valueAfter(linesOf(safety()), label)

    fun hasBanner(text: String): Boolean = content().getByText(exactly(text)).filter(visible()).first().isVisible

    /** Khối thay cho giám sát 3 bước khi biển chưa đăng ký. */
    fun unregisteredBlock(): Frame? = unregistered().takeIf { it.isVisible }?.let(::frame)

    fun showsUnregistered(): Boolean = unregistered().isVisible

    fun unregisteredIconColor(): CssColor.Rgba = colorOf(unregistered().locator("svg.lucide-ban").first(), "color")

    fun unregisteredTitleColor(): CssColor.Rgba = colorOf(unregistered().locator("h3, h4, p").first(), "color")

    fun unregisteredButton(): ControlState? = stateOf(unregistered().locator("button"))

    fun openRegistration() = unregistered().locator("button").first().click()

    // ── Kết quả gần đây ───────────────────────────────────────────────────────

    fun recentRows(): List<RecentRow> = recentRowLocators().all().map { row ->
        val badge = row.locator("[class*='border'][class*='bg-']:visible").last()
        RecentRow(row.visibleLines(), row.locator("img").first().isVisible, badge.innerText().trim(), paintOf(badge))
    }

    /** Chữ từng dòng, mới nhất ở trên. */
    fun recentLines(): List<List<String>> = recentRowLocators().allInnerTexts().map(::splitLines)

    fun recentMessageColor(text: String): CssColor.Rgba? =
        recent().getByText(text).last().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun recentHasTitleIcon(): Boolean = title(Panel.RECENT).locator("xpath=..").locator("svg").first().isVisible

    fun refreshIconColor(): CssColor.Rgba? =
        refreshButton().locator("svg").takeIf { it.isVisible }?.let { colorOf(it, "color") }

    /** Bấm làm mới rồi đọc response của request gửi ngay sau lần bấm; null khi web không gửi request nhật ký. */
    fun refreshRecent(): Refresh? =
        sentRequest(LOG_PATH) { refreshButton().click() }?.let { Refresh(it.query["areaId"], it.status) }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun title(panel: Panel): Locator = content().getByText(exactly(panel.en, panel.vi)).filter(visible()).first()

    private fun panel(panel: Panel): Locator = panel(exactly(panel.en, panel.vi))

    private fun setup(): Locator = panel(Panel.SETUP)

    private fun live(): Locator = panel(Panel.LIVE)

    private fun plate(): Locator = panel(Panel.PLATE)

    private fun plateFrame(): Locator = plate().locator("[class*='bg-gray-900']:visible").first()

    private fun recent(): Locator = panel(Panel.RECENT)

    /** Mỗi dòng là khối chỉ có một ngày: khối nhỏ nhất có ảnh, dòng thiếu ảnh thì lấy khối lớn nhất. */
    private fun recentRowLocators(): Locator = recent().getByText(DATE)
        .locator("xpath=(ancestor::*[$ONE_DATE][.//img][1] | ancestor::*[$ONE_DATE][not(.//img)][last()])[1]").filter(visible())

    private fun zoneSelect(): Locator = setup().locator("select:visible").first()

    private fun cameraFieldLocator(): Locator =
        setup().getByText(exactly("Camera")).first().locator("xpath=following-sibling::*[1]")

    private fun drawButtons(): Locator = setup().button(DRAW)

    /** Dòng chỉ có một nút Draw zone, để không lấy khối chung của nhiều dòng. */
    private fun cameraRow(code: String): Locator =
        innermost(setup(), having("input[type=checkbox]"), *havingOneButton(DRAW), havingText(code))

    private fun havingOneButton(name: Pattern): Array<Locator.FilterOptions> {
        val button = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(name))
        return arrayOf(Locator.FilterOptions().setHas(button), Locator.FilterOptions().setHasNot(button.nth(1)))
    }

    private fun checkbox(row: Locator): Locator = row.locator("input[type=checkbox]").first()

    private fun selectAllLink(): Locator = setup().getByText(exactly("Select all", "Chọn tất cả")).first()

    /** Khối nhỏ nhất có nhãn, ô nhập và nút, không gồm khối thời gian còn lại. */
    private fun durationBlock(kind: Duration): Locator = (Duration.entries - kind).fold(
        setup().getByText(kind.label).first().locator("xpath=ancestor::*[.//input and .//button]"),
    ) { blocks, other -> blocks.filter(withoutText(other.label)) }.last()

    private fun durationInput(kind: Duration): Locator = durationBlock(kind).locator("input").first()

    private fun zoneButton(name: Pattern): Locator = setup().button(name)

    private fun running(): Locator = setup().locator("div[class*='bg-green-50']:visible").first()

    private fun perCameraTitle(): Locator = setup().getByText(exactly("Per camera", "Từng camera")).first()

    /** Chỉ tìm phía sau tiêu đề Per camera, vì mã camera còn ở danh sách camera và khung xanh. */
    private fun perCameraRow(code: String): Locator = listOf(visible(), *havingOneButton(CAMERA_ACTION), havingText(code))
        .fold(perCameraTitle().locator("xpath=following::*[self::div or self::li or self::tr]"), Locator::filter).last()

    /** Khối nhỏ nhất có [part] và mã [code] mà không có mã khác trong [codes]. Mã nằm ở thanh dưới của ô, ngoài phần có hình. */
    private fun tileWith(code: String, codes: List<String>, part: Locator.FilterOptions): Locator =
        innermost(live(), havingText(code), part, *(codes - code).map { withoutText(word(it)) }.toTypedArray())

    private fun labelledTile(code: String, codes: List<String>): Locator = tileWith(code, codes, Locator.FilterOptions().setHas(page.getByText(LIVE)))

    private fun drawnZone(tile: Locator): Locator = tile.locator("polygon, path[stroke-dasharray]").first()

    private fun isDashed(zone: Locator): Boolean = zone.evaluateAll("es => es.some(e => getComputedStyle(e).strokeDasharray !== 'none')") == true

    private fun safety(): Locator = Step.entries.fold(content().locator("div:visible")) { found, step ->
        found.filter(Locator.FilterOptions().setHas(page.getByText(step.label)))
    }.last()

    /** Thẻ bo góc gần nhất chỉ có tên bước [step]. */
    private fun stepCard(step: Step): Locator = (Step.entries - step).fold(
        safety().getByText(step.label).first().locator("xpath=ancestor::*[contains(@class,'rounded')]"),
    ) { cards, other -> cards.filter(withoutText(other.label)) }.last()

    private fun unregistered(): Locator = innermost(content(), having("svg.lucide-ban"), having("button"))

    private fun refreshButton(): Locator = recent().locator("button:has(svg.lucide-refresh-cw)").first()

    companion object {
        const val NO_RESULT = "No recognition result yet"
        const val NO_RESULT_NOTE = "Nothing appears here until the disinfection service reports a vehicle at the selected gate. " +
            "A plate read is what the guard acts on, so this panel never fills itself in."
        const val CAMERAS_TITLE = "Cameras in this area"
        private const val LOG_PATH = "/api/vehicle-access/log"
        private val DRAW = exactly("Draw zone", "Vẽ vùng")
        private val SAVE = exactly("Save", "Lưu")
        private val USE_DEFAULT = exactly("Use default", "Dùng mặc định")
        private val LIVE = exactly("LIVE", "TRỰC TIẾP")
        private val RUNNING = exactly("Running", "Đang chạy")
        private val DATE = Pattern.compile("\\d{2}/\\d{2}/\\d{4}")
        private const val ONE_DATE = "count(.//text()[starts-with(normalize-space(translate(., '123456789', '000000000')), '00/00/0000')]) = 1"
        private val START_ZONE = Pattern.compile("^\\s*(Start pipeline( for zone \\(\\d+\\))?|Bật pipeline( cho khu vực \\(\\d+\\))?)\\s*$", Pattern.CASE_INSENSITIVE)
        private val STOP_ZONE = Pattern.compile("^\\s*(Stop pipeline( for zone \\(\\d+\\))?|Tắt pipeline( cho khu vực \\(\\d+\\))?)\\s*$", Pattern.CASE_INSENSITIVE)
        private val STOP_CAMERA = exactly("Stop pipeline for this camera")
        private val CAMERA_ACTION = exactly("Start pipeline for this camera", "Stop pipeline for this camera")
    }
}
