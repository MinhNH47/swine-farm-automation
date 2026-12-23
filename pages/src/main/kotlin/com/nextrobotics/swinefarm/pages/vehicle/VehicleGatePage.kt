package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.TimeoutError
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.net.URLDecoder
import java.util.regex.Pattern

/** Tab Vehicle Verification: thiết lập cổng, pipeline, xem trực tiếp, kết quả biển số, giám sát 3 bước, kết quả gần đây. */
class VehicleGatePage(tab: Page? = null) : VehiclePanelPage(tab) {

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
    data class Frame(val lines: List<String>, val paint: Paint, val hasIcon: Boolean)
    data class DurationBlock(
        val lines: List<String>, val value: String, val paint: Paint, val iconColor: CssColor.Rgba,
        val editable: Boolean, val save: ControlState?, val useDefault: ControlState?, val error: FieldError?,
    )
    data class PerCamera(val lines: List<String>, val running: Boolean, val dot: CssColor.Rgba, val status: CssColor.Rgba?)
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

    fun panelLines(panel: Panel): List<String> = panel(panel).visibleLines()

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

    fun typeDuration(kind: Duration, value: String) = typeInto(durationInput(kind), value)

    fun pressSaveDuration(kind: Duration) = press(durationBlock(kind).button(SAVE))

    fun pressDefaultDuration(kind: Duration) = press(durationBlock(kind).button(USE_DEFAULT))

    // ── Pipeline ──────────────────────────────────────────────────────────────

    fun startZone(): ControlState? = stateOf(zoneButton(START_ZONE))

    fun stopZone(): ControlState? = stateOf(zoneButton(STOP_ZONE))

    fun pressStartZone() = press(zoneButton(START_ZONE))

    fun pressStopZone() = press(zoneButton(STOP_ZONE))

    /** Khung xanh báo pipeline đang chạy; null khi không có. */
    fun runningFrame(): Frame? =
        setup().locator("div[class*='bg-green-50']:visible").first().takeIf { it.isVisible }?.let(::frame)

    fun setupLines(): List<String> = setup().visibleLines()

    fun hasPerCameraSection(): Boolean = setup().getByText(exactly("Per camera", "Từng camera")).first().isVisible

    fun perCamera(code: String): PerCamera? {
        val row = perCameraRow(code)
        if (!row.isVisible) return null
        val status = row.getByText(RUNNING).first()
        return PerCamera(
            row.visibleLines(), row.button(STOP_CAMERA).first().isVisible,
            colorOf(row.locator("span[class*='rounded-full']").first(), "background-color"),
            status.takeIf { it.isVisible }?.let { colorOf(it, "color") },
        )
    }

    fun perCameraButton(code: String): ControlState? = stateOf(perCameraRow(code).button(CAMERA_ACTION))

    fun pressPerCamera(code: String) = press(perCameraRow(code).button(CAMERA_ACTION))

    // ── Xem trực tiếp ─────────────────────────────────────────────────────────

    /** Chữ cùng hàng với tiêu đề khối, không gồm tiêu đề. */
    fun liveHeader(): String = title(Panel.LIVE).locator("xpath=ancestor::*[contains(@class,'justify-between')][1]")
        .visibleLines().filterNot { it == Panel.LIVE.en || it == Panel.LIVE.vi }.joinToString(" ")

    /** Khung tối khi chưa chọn camera. */
    fun idleFrame(): Frame? =
        live().locator("div[class*='bg-gray-900']:visible").first().takeIf { it.isVisible }?.let(::frame)

    fun tile(code: String): LiveTile? {
        val tile = innermost(live(), havingText(code), Locator.FilterOptions().setHas(page.getByText(LIVE)))
        if (!tile.isVisible) return null
        val zone = tile.locator("polygon, path[stroke-dasharray]").first()
        val label = tile.getByText(exactly("Vehicle zone", "Vùng phương tiện")).first()
        val dot = tile.getByText(LIVE).first().locator("xpath=ancestor-or-self::*[.//span[contains(@class,'rounded-full')]][1]")
            .locator("span[class*='rounded-full']").first()
        val drawn = zone.isVisible
        return LiveTile(
            tile.visibleLines(), boxOf(tile), if (dot.isVisible) colorOf(dot, "background-color") else null,
            drawn && zone.evaluate("e => getComputedStyle(e).strokeDasharray") != "none",
            if (drawn) colorOf(zone, "stroke") else null, if (label.isVisible) paintOf(label) else null,
        )
    }

    /** true khi có video của [code] đang phát. */
    fun isPlaying(code: String): Boolean {
        val media = innermost(live(), havingText(code)).locator("video, img").first()
        return media.isVisible && media.evaluate(
            "e => e.tagName === 'IMG' ? e.complete && e.naturalWidth > 0 : !e.paused && e.readyState >= 2 && e.videoWidth > 0",
        ) == true
    }

    // ── Kết quả biển số, giám sát 3 bước ──────────────────────────────────────

    fun plateShown(): Frame? =
        plate().locator("[class*='bg-gray-900']:visible").first().takeIf { it.isVisible }?.let(::frame)

    fun plateField(label: String): String? = valueAfter(plate(), label)

    fun plateTag(text: String): Paint? = plate().getByText(exactly(text)).first().takeIf { it.isVisible }?.let(::paintOf)

    fun plateTextColor(text: String): CssColor.Rgba? =
        plate().getByText(exactly(text)).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun hasSafetyPanel(): Boolean = safety().isVisible

    fun safetyBox(): BoundingBox? = boxOf(safety())

    fun step(step: Step): StepState? {
        val card = safety().getByText(step.label).first().locator("xpath=ancestor::*[contains(@class,'rounded')][1]")
        if (!card.isVisible) return null
        val texts = card.locator("p, span, div").all().filter { it.isVisible && it.locator("*").count() == 0 }
        return StepState(card.visibleLines(), texts.associate { it.innerText().trim() to colorOf(it, "color") })
    }

    /** Nhãn kết quả chung cùng hàng với [label]. */
    fun compliance(label: String): String? = valueAfter(safety(), label)

    fun hasBanner(text: String): Boolean = content().getByText(exactly(text)).filter(visible()).first().isVisible

    /** Khối thay cho giám sát 3 bước khi biển chưa đăng ký. */
    fun unregisteredBlock(): Frame? = unregistered().takeIf { it.isVisible }?.let(::frame)

    fun unregisteredIconColor(): CssColor.Rgba = colorOf(unregistered().locator("svg.lucide-ban").first(), "color")

    fun unregisteredTitleColor(): CssColor.Rgba = colorOf(unregistered().locator("h3, h4, p").first(), "color")

    fun unregisteredButton(): ControlState? = stateOf(unregistered().locator("button"))

    fun openRegistration() = unregistered().locator("button").first().click()

    // ── Kết quả gần đây ───────────────────────────────────────────────────────

    fun recentRows(): List<RecentRow> = recent().getByText(DATE).all()
        .map { it.locator("xpath=ancestor::*[.//img][1]") }.filter { it.isVisible }.map { row ->
            val badge = row.locator("[class*='border'][class*='bg-']:visible").last()
            RecentRow(row.visibleLines(), row.locator("img").first().isVisible, badge.innerText().trim(), paintOf(badge))
        }

    fun recentMessageColor(text: String): CssColor.Rgba? =
        recent().getByText(text).last().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun recentHasTitleIcon(): Boolean = title(Panel.RECENT).locator("xpath=..").locator("svg").first().isVisible

    fun refreshIconColor(): CssColor.Rgba? =
        refreshButton().locator("svg").takeIf { it.isVisible }?.let { colorOf(it, "color") }

    /** Bấm làm mới rồi đọc response của request gửi ngay sau lần bấm; null khi web không gửi request nhật ký. */
    fun refreshRecent(): Refresh? {
        val request = try {
            page.waitForRequest(
                { NetworkRecorder.pathOf(it.url()) == LOG_PATH },
                Page.WaitForRequestOptions().setTimeout(REFRESH_WINDOW),
            ) { refreshButton().click() }
        } catch (_: TimeoutError) {
            return null
        }
        val response = request.response() ?: return null
        val query = request.url().substringAfter('?', "").split('&')
        return Refresh(
            query.firstOrNull { it.startsWith("areaId=") }?.substringAfter('=')
                ?.let { URLDecoder.decode(it, Charsets.UTF_8) },
            response.status(),
        )
    }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun title(panel: Panel): Locator = content().getByText(exactly(panel.en, panel.vi)).filter(visible()).first()

    private fun panel(panel: Panel): Locator = panel(exactly(panel.en, panel.vi))

    private fun setup(): Locator = panel(Panel.SETUP)

    private fun live(): Locator = panel(Panel.LIVE)

    private fun plate(): Locator = panel(Panel.PLATE)

    private fun recent(): Locator = panel(Panel.RECENT)

    private fun frame(locator: Locator): Frame = Frame(locator.visibleLines(), paintOf(locator), locator.locator("svg").first().isVisible)

    private fun zoneSelect(): Locator = setup().locator("select:visible").first()

    private fun cameraFieldLocator(): Locator =
        setup().getByText(exactly("Camera")).first().locator("xpath=following-sibling::*[1]")

    private fun drawButtons(): Locator = setup().button(DRAW)

    private fun cameraRow(code: String): Locator =
        innermost(setup(), having("input[type=checkbox]"), Locator.FilterOptions().setHas(page.getByText(DRAW)), havingText(code))

    private fun checkbox(row: Locator): Locator = row.locator("input[type=checkbox]").first()

    private fun selectAllLink(): Locator = setup().getByText(exactly("Select all", "Chọn tất cả")).first()

    private fun durationBlock(kind: Duration): Locator =
        setup().getByText(kind.label).first().locator("xpath=ancestor::*[.//input and .//button][1]")

    private fun durationInput(kind: Duration): Locator = durationBlock(kind).locator("input").first()

    private fun zoneButton(name: Pattern): Locator = setup().button(name)

    private fun perCameraRow(code: String): Locator =
        innermost(setup(), Locator.FilterOptions().setHas(page.getByRole(
            AriaRole.BUTTON, Page.GetByRoleOptions().setName(CAMERA_ACTION))), havingText(code))

    private fun safety(): Locator = Step.entries.fold(content().locator("div:visible")) { found, step ->
        found.filter(Locator.FilterOptions().setHas(page.getByText(step.label)))
    }.last()

    private fun unregistered(): Locator = innermost(content(), having("svg.lucide-ban"), having("button"))

    private fun refreshButton(): Locator = recent().locator("button:has(svg.lucide-refresh-cw)").first()

    companion object {
        const val NO_RESULT = "No recognition result yet"
        const val NO_RESULT_NOTE = "Nothing appears here until the disinfection service reports a vehicle at the selected gate. " +
            "A plate read is what the guard acts on, so this panel never fills itself in."
        const val CAMERAS_TITLE = "Cameras in this area"
        private const val REFRESH_WINDOW = 1_000.0
        private const val LOG_PATH = "/api/vehicle-access/log"
        private val DRAW = exactly("Draw zone", "Vẽ vùng")
        private val SAVE = exactly("Save", "Lưu")
        private val USE_DEFAULT = exactly("Use default", "Dùng mặc định")
        private val LIVE = exactly("LIVE", "TRỰC TIẾP")
        private val RUNNING = exactly("Running", "Đang chạy")
        private val DATE = Pattern.compile("\\d{2}/\\d{2}/\\d{4}")
        private val START_ZONE = Pattern.compile("^\\s*(Start pipeline( for zone \\(\\d+\\))?|Bật pipeline( cho khu vực \\(\\d+\\))?)\\s*$", Pattern.CASE_INSENSITIVE)
        private val STOP_ZONE = Pattern.compile("^\\s*(Stop pipeline( for zone \\(\\d+\\))?|Tắt pipeline( cho khu vực \\(\\d+\\))?)\\s*$", Pattern.CASE_INSENSITIVE)
        private val STOP_CAMERA = exactly("Stop pipeline for this camera")
        private val CAMERA_ACTION = exactly("Start pipeline for this camera", "Stop pipeline for this camera")
    }
}
