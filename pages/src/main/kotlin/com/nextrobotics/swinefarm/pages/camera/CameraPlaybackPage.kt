package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.Response
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.regex.Pattern

class CameraPlaybackPage : BasePage() {
    private var workspaceResponse: Response? = null
    data class Option(val value: String, val label: String)
    data class Style(val background: CssColor.Rgba, val text: CssColor.Rgba, val dashed: Boolean)
    data class Slot(val label: String, val style: Style, val enabled: Boolean)
    data class Day(val number: Int, val disabled: Boolean, val selected: Boolean, val style: Style)
    data class ClockMark(val time: String, val fraction: Double, val color: CssColor.Rgba)
    data class Video(val position: Double, val paused: Boolean, val ready: Boolean, val speed: Double)
    data class Blocks(val camera: BoundingBox?, val date: BoundingBox?, val player: BoundingBox?, val timeline: BoundingBox?)
    data class Seek(val button: String?, val target: String?, val message: String?, val orange: Boolean,
        val round: Boolean, val markerFraction: Double?)
    data class Overlay(val text: String, val box: BoundingBox?)
    enum class Control(val icon: String) {
        PREVIOUS("skip-back"), BACK("rotate-ccw"), PLAY("play"), PAUSE("pause"), FORWARD("rotate-cw"),
        NEXT("skip-forward"), FULLSCREEN("maximize")
    }

    fun open() {
        navigate(PATH)
    }

    fun observeWorkspace() {
        page.onResponse { response ->
            if (NetworkRecorder.pathOf(response.url()) == WORKSPACE_PATH && response.request().method() == "GET") {
                workspaceResponse = response
            }
        }
    }

    fun workspaceResponseReceived(): Boolean = workspaceResponse != null

    fun workspaceResult(): ApiResult? = workspaceResponse?.let { response ->
        ApiResult(response.status(), runCatching { response.text() }.getOrDefault(""))
    }

    fun reloadWorkspace() {
        workspaceResponse = null
        reload()
    }

    fun waitForHeading(timeoutMs: Number = 10_000): Boolean = appears(heading(), timeoutMs)
    fun headingText(): String? = text(heading())
    fun subtitle(): String? = text(heading().locator("xpath=../following-sibling::p[1]"))
    fun filmIconColor(): CssColor.Rgba? = heading().locator("xpath=..").locator("svg").first()
        .takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun cameraTitle(): String? = text(camera().locator("h3"))
    fun cameraLabels(): List<String> = camera().locator("label:visible").allInnerTexts().map(String::trim)
    fun selectors(): List<BoundingBox?> = camera().locator("select:visible").all().map(::boxOf)
    fun hasFarmField(): Boolean = camera().getByText(FARM_NAME).isVisible ||
        camera().locator("input:visible, select[aria-label*='farm' i]:visible").isVisible
    fun leftSectionCount(): Int = camera().locator("xpath=..").locator("section:visible").count()
    fun hasRecordingControl(): Boolean = root().getByText(RECORDING).filter(Locator.FilterOptions().setVisible(true)).count() > 0 ||
        root().getByRole(AriaRole.SWITCH).all().any { it.isVisible }

    fun zones(): List<Option> = options(zoneSelect())
    fun cameras(): List<Option> = options(cameraSelect())
    fun chooseZone(zone: String) = zoneSelect().selectOption(SelectOption().setLabel(zone))
    fun chooseCamera(id: String) = cameraSelect().selectOption(id)
    fun showAllZones() = zoneSelect().selectOption("")
    fun cameraChoicesLoaded(): Boolean = cameraSelect().isEnabled ||
        cameraSelect().locator("option").allTextContents().none { it.contains("Loading", ignoreCase = true) }
    fun selectedCamera(): Option? {
        val selected = cameraSelect().locator("option:checked")
        val value = selected.getAttribute("value")?.takeIf(String::isNotBlank) ?: return null
        return Option(value, selected.textContent().trim())
    }

    fun dateHeading(): String? = text(date().locator("h3"))
    fun selectedDate(): LocalDate? = dateHeading()?.let { DATE_VALUE.find(it)?.value }
        ?.let { runCatching { LocalDate.parse(it, DATE) }.getOrNull() }
    fun monthHeading(): String? = text(calendar().locator("[aria-live=polite]").first())
    fun weekdays(): List<String> = calendar().locator("thead th").allInnerTexts().map(String::trim)
    fun firstWeekdayName(): String? = calendar().locator("thead th").first().getAttribute("aria-label")
    fun retentionNote(): String? = text(date().locator("p").last())
    fun calendarVisible(): Boolean = calendar().isVisible
    fun monthNavigationVisible(): Boolean = monthButton(false).isVisible && monthButton(true).isVisible
    fun nextMonthStyle(): Style = style(monthButton(true))
    fun nextMonthDisabled(): Boolean = monthButton(true).isDisabled
    fun changeMonth(next: Boolean, attemptDisabled: Boolean = false) = click(monthButton(next), force = attemptDisabled)
    fun selectDay(day: LocalDate, attemptDisabled: Boolean = false) = click(dayButton(day), force = attemptDisabled)
    fun tapToday(day: LocalDate) {
        click(todayButton(day), touch = true)
    }

    fun selectWorkspaceDay(day: LocalDate, today: LocalDate) {
        if (calendar().isVisible) {
            selectDay(day)
        } else {
            val button = if (day == today) todayButton(day) else date().getByRole(
                AriaRole.BUTTON, Locator.GetByRoleOptions().setName(day.format(SHORT_DATE)).setExact(true),
            )
            click(button, touch = true)
        }
    }

    fun todayStyle(day: LocalDate): Style = style(todayButton(day))
    fun todaySelected(day: LocalDate): Boolean = todayButton(day).let {
        it.getAttribute("aria-selected") == "true" || it.getAttribute("aria-pressed") == "true"
    }
    fun day(day: LocalDate): Day = readDay(dayButton(day))
    fun monthDays(): List<Day> = calendar().locator(DAYS).all().map(::readDay)

    fun blocks(): Blocks = Blocks(boxOf(camera()), boxOf(date()), boxOf(player()), boxOf(timeline()))
    fun horizontallyFits(): Boolean = !hasHorizontalScroll() && listOf(player(), timeline()).all { block ->
        block.evaluate("""e => {
            const r = e.getBoundingClientRect();
            return r.width > 0 && r.left >= 0 && r.right <= innerWidth && e.scrollWidth <= e.clientWidth;
        }""") == true
    }

    fun playerHeading(): String? = text(player().locator("xpath=./div[1]").locator("span").first())
    fun playerMessage(): String? = text(screen().locator("p").first())
    fun playIconVisible(): Boolean = screen().locator("svg.lucide-circle-play").isVisible
    fun controlsVisible(): Boolean = control(Control.PLAY).isVisible || control(Control.PAUSE).isVisible
    fun progressVisible(): Boolean = progress().isVisible
    private fun downloadButton() = root().locator("[download], button:has(svg.lucide-download)")
        .or(root().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(DOWNLOAD)))
        .filter(Locator.FilterOptions().setVisible(true))

    fun downloadVisible(): Boolean = downloadButton().isVisible

    data class Clip(val downloads: Int, val decoded: Boolean, val sameFrame: Boolean?)

    /** Chỉ mở bản tải tạm trong trang trắng cục bộ. Không lưu clip vào báo cáo. */
    fun inspectDownloadedClip(): Clip {
        val sample = screen().locator("video").evaluate("""v => {
            const sample = $SAMPLE_FRAME;
            return [v.currentTime, sample(v)];
        }""") as List<*>
        val downloads = mutableListOf<com.microsoft.playwright.Download>()
        val observer = java.util.function.Consumer<com.microsoft.playwright.Download> { downloads.add(it) }
        page.onDownload(observer)
        try {
            val file = page.waitForDownload { downloadButton().click() }
            if (file.failure() != null) return Clip(downloads.size, false, null)
            val local = page.context().newPage()
            try {
                local.setContent("""<input type="file"><video muted></video>""")
                local.locator("input").setInputFiles(file.path())
                val result = local.evaluate("""async ([time, expected]) => {
                    const sample = $SAMPLE_FRAME;
                    const v = document.querySelector('video');
                    const url = URL.createObjectURL(document.querySelector('input').files[0]);
                    try {
                        const ready = new Promise(resolve => {
                            v.onerror = () => resolve(false);
                            v.onloadeddata = () => {
                                v.onseeked = () => resolve(true);
                                v.currentTime = time;
                            };
                            setTimeout(() => resolve(false), 10000);
                        });
                        v.src = url;
                        if (!await ready || !v.videoWidth || !v.videoHeight) return [false, null];
                        const frame = sample(v);
                        return [true, frame && expected ? frame === expected : null];
                    } finally { URL.revokeObjectURL(url); }
                }""", sample) as List<*>
                return Clip(downloads.size, result[0] == true, result[1] as? Boolean)
            } finally {
                local.close()
            }
        } finally {
            page.offDownload(observer)
            downloads.forEach { it.delete() }
        }
    }

    fun timelineHeading(): String? = text(timeline().locator("h3"))
    fun timelineFootnotes(): List<String> = timeline().locator("p:visible").allInnerTexts().map(String::trim)
    fun legendLabels(): List<String> = legend().allInnerTexts().map(String::trim)
    fun legendStyles(): List<Style> = legend().all().map { style(it.locator("span").first()) }
    fun timelineTicks(): List<String> = strip().locator("xpath=following-sibling::div[1]/span").allInnerTexts().map(String::trim)
    fun slots(): List<Slot> = strip().locator(SLOT_BUTTON).all().map(::readSlot)
    fun slotCount(): Int = strip().locator(SLOT_BUTTON).count()
    fun slot(range: String): Slot = readSlot(slotButton(range))
    fun clickSlot(range: String, touch: Boolean = false, attemptDisabled: Boolean = false) =
        click(slotButton(range), touch, attemptDisabled)
    fun hoverSlot(range: String): String? {
        slotButton(range).locator("xpath=..").hover()
        val tooltip = page.locator("[data-slot=tooltip-content]:visible").last()
        return if (appears(tooltip, 2_000)) text(tooltip) else null
    }

    fun clockMark(): ClockMark? {
        val marker = strip().locator("span.absolute").filter(Locator.FilterOptions().setHasText(CLOCK.toPattern())).first()
        if (!marker.isVisible) return null
        val line = strip().locator("span.absolute").filter(Locator.FilterOptions().setHasNotText(CLOCK.toPattern())).first()
        val stripBox = boxOf(strip()) ?: return null
        val markerBox = boxOf(marker) ?: return null
        return ClockMark(
            CLOCK.find(marker.innerText())?.value.orEmpty(),
            ((boxOf(line)?.x ?: markerBox.x) - stripBox.x) / stripBox.width,
            colorOf(if (line.isVisible) line else marker, "background-color"),
        )
    }

    fun video(): Video? {
        val video = screen().locator("video")
        if (!video.isVisible) return null
        val data = video.evaluate("""v => [v.currentTime, v.paused, v.readyState >= 2 && v.videoWidth > 0 && !v.seeking, v.playbackRate]""") as List<*>
        return Video((data[0] as Number).toDouble(), data[1] == true, data[2] == true, (data[3] as Number).toDouble())
    }

    fun waitForProgress(previous: Video?, timeoutMs: Number): Boolean {
        var first = previous
        return waitUntil(timeoutMs) {
            val current = video()
            if (current == null || !current.ready || current.paused) return@waitUntil false
            val baseline = first ?: current.also { first = it }
            current.position >= baseline.position + 0.10
        }
    }

    fun overlayClock(): Overlay? = overlay(VIDEO_CLOCK)
    fun overlaySpeed(): Overlay? = overlay(SPEED_LABEL)
    fun videoBox(): BoundingBox? = boxOf(screen())
    fun progressClock(): String? = text(progressClockLabel())
    fun progressLabels(): List<String> = progressTrack().locator("xpath=following-sibling::div[1]/span").allInnerTexts().map(String::trim)
    fun progressColors(): List<CssColor.Rgba> {
        val input = progress()
        if (!input.isVisible) return emptyList()
        val track = progressTrack()
        val buffers = track.locator("span[style]:not([class*='amber']):not([class*='orange'])").all()
        return listOf(colorOf(input, "accent-color")) +
            buffers.firstOrNull()?.let { listOf(colorOf(it, "background-color")) }.orEmpty() +
            colorOf(track.locator("div").first(), "background-color")
    }

    fun clickProgress(fraction: Double) {
        val bar = progress()
        bar.scrollIntoViewIfNeeded()
        val box = bar.boundingBox() ?: return
        val inset = box.height / 2
        page.mouse().click(box.x + inset + fraction * (box.width - 2 * inset), box.y + box.height / 2)
    }

    fun clickControl(which: Control, touch: Boolean = false) = click(control(which), touch)
    fun clickSeekControl(which: Control): Double? {
        val button = control(which)
        button.evaluate("""e => {
            delete window.__swineFarmSeekClick;
            e.addEventListener('click', event => {
                window.__swineFarmSeekClick = performance.timeOrigin + event.timeStamp;
            }, {capture: true, once: true});
        }""")
        click(button)
        return (page.evaluate("() => window.__swineFarmSeekClick") as? Number)?.toDouble()
    }
    fun controlRowBoxes(): List<BoundingBox?> =
        listOf(Control.PREVIOUS, Control.BACK, Control.PAUSE, Control.FORWARD, Control.NEXT).map { boxOf(control(it)) } +
            listOf(boxOf(progressClockLabel()), boxOf(speedCaption()), boxOf(speedGroup()), boxOf(control(Control.FULLSCREEN)))
    fun progressBox(): BoundingBox? = boxOf(progressTrack())
    fun speedLabel(): String? = text(speedCaption())
    fun speedStyles(): Map<String, Style> = speedGroup().locator("button:visible").all().associate { it.innerText().trim() to style(it) }
    fun chooseSpeed(rate: String) = click(speedGroup().getByRole(
        AriaRole.BUTTON, Locator.GetByRoleOptions().setName(rate).setExact(true),
    ))
    fun pauseStyle(): Style = style(control(Control.PAUSE))
    fun pauseIsRound(): Boolean = round(control(Control.PAUSE))
    fun videoIsFullscreen(): Boolean = screen().evaluate("""e => {
        const target = document.fullscreenElement || document.webkitFullscreenElement;
        if (!target || !(target.contains(e) || e.contains(target))) return false;
        const r = target.getBoundingClientRect();
        return r.width >= innerWidth - 1 && r.height >= innerHeight - 1;
    }""") == true
    fun escapeFullscreen() = page.keyboard().press("Escape")

    fun seekState(which: Control): Seek {
        val label = control(which).locator("xpath=following-sibling::*[1]")
        val bar = progressTrack()
        val target = bar.getByText(SEEK_AMOUNT).first()
        val marker = target.locator("xpath=preceding-sibling::*[1]")
        val message = screen().getByRole(AriaRole.STATUS)
        val barBox = boxOf(bar)
        val markerBox = boxOf(marker)
        val fraction = if (barBox != null && markerBox != null)
            (markerBox.x + markerBox.width / 2 - barBox.x) / barBox.width else null
        return Seek(
            text(label), text(target), text(message),
            label.isVisible && target.isVisible && marker.isVisible &&
                listOf(label, target, marker).all {
                    colorOf(it, "color").isOrange || colorOf(it, "background-color").isOrange ||
                        colorOf(it, "border-top-color").isOrange
                },
            marker.isVisible && round(marker), fraction,
        )
    }

    fun visibleText(): String = root().evaluate("""e => {
        const result = [];
        const walker = document.createTreeWalker(e, NodeFilter.SHOW_TEXT);
        for (let node = walker.nextNode(); node; node = walker.nextNode()) {
            const parent = node.parentElement;
            if (!node.textContent.trim() || parent.closest('select') || !parent.getClientRects().length) continue;
            if (getComputedStyle(parent).visibility === 'visible') result.push(node.textContent.trim());
        }
        for (const select of e.querySelectorAll('select')) {
            if (select.getClientRects().length && getComputedStyle(select).visibility === 'visible') {
                const option = select.selectedOptions[0];
                if (option) result.push(option.label);
            }
        }
        return result.join('\n');
    }""") as String
    fun timelineHasMessage(message: String): Boolean = timeline().getByText(
        message, Locator.GetByTextOptions().setExact(true),
    ).isVisible

    private fun heading(): Locator = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(HEADINGS).setLevel(1))
    private fun root(): Locator = heading().locator("xpath=../../..")
    private fun camera(): Locator = root().locator("section").filter(Locator.FilterOptions().setHas(page.locator("select"))).first()
    private fun date(): Locator = root().locator("section:has(.rdp)")
    private fun player(): Locator = root().locator("div.overflow-hidden:has(video)").last()
    private fun screen(): Locator = player().locator("video").locator("xpath=..")
    private fun timeline(): Locator = root().locator("section").filter(Locator.FilterOptions().setHas(
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(TIMELINE_TITLE)),
    ))
    private fun legend(): Locator = timeline().locator("h3").locator("xpath=following-sibling::div[1]/span")
    private fun strip(): Locator = timeline().locator("div:has(> [data-slot=tooltip-trigger] > button[aria-label])")
    private fun zoneSelect(): Locator = camera().locator("select").nth(0)
    private fun cameraSelect(): Locator = camera().locator("select").nth(1)
    private fun calendar(): Locator = date().locator(".rdp")
    private fun monthButton(next: Boolean): Locator = calendar().locator(if (next) "button[name=next-month]" else "button[name=previous-month]")
    private fun dayButton(day: LocalDate): Locator =
        calendar().locator(DAYS).filter(Locator.FilterOptions().setHasText(Regex("^" + day.dayOfMonth + "$").toPattern()))
    private fun todayButton(day: LocalDate): Locator =
        if (calendar().isVisible) dayButton(day) else date().getByRole(
            AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Today").setExact(true),
        )
    private fun slotButton(range: String): Locator =
        strip().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(Regex("^" + Regex.escape(range) + "(?: |$)").toPattern()))
    private fun control(which: Control): Locator = player().locator("button:has(svg.lucide-" + which.icon + ")").first()
    private fun speedGroup(): Locator = player().getByRole(AriaRole.GROUP).filter(Locator.FilterOptions().setHasText(SPEED_LABEL))
    private fun speedCaption(): Locator = speedGroup().locator("xpath=preceding-sibling::span[1]")
    private fun progress(): Locator = player().locator("input[type=range], [role=slider]").first()
    private fun progressTrack(): Locator = progress().locator("xpath=..")
    private fun progressClockLabel(): Locator = player().getByText(PROGRESS_TIME).first()

    private fun options(select: Locator): List<Option> = select.locator("option").all().mapNotNull {
        val value = it.getAttribute("value")?.takeIf(String::isNotBlank) ?: return@mapNotNull null
        Option(value, it.textContent().trim())
    }

    private fun readDay(button: Locator): Day =
        Day(button.innerText().trim().toInt(), button.isDisabled, button.getAttribute("aria-selected") == "true", style(button))
    private fun readSlot(button: Locator): Slot {
        val base = style(button)
        val fill = button.locator("span[style]").first()
        val painted = if (fill.isVisible) base.copy(background = colorOf(fill, "background-color")) else base
        return Slot(button.getAttribute("aria-label").orEmpty(), painted, button.isEnabled)
    }

    private fun style(locator: Locator): Style =
        Style(colorOf(locator, "background-color"), colorOf(locator, "color"),
            locator.evaluate("""e => ['top','right','bottom','left'].some(side => getComputedStyle(e).getPropertyValue('border-' + side + '-style') === 'dashed')""") == true)

    private fun round(locator: Locator): Boolean = locator.evaluate("""e => {
        const r = e.getBoundingClientRect();
        const raw = getComputedStyle(e).borderTopLeftRadius;
        const value = parseFloat(raw) * (raw.endsWith('%') ? Math.min(r.width, r.height) / 100 : 1);
        return value >= r.height / 2 && Math.abs(r.width - r.height) <= 2;
    }""") == true

    private fun overlay(pattern: java.util.regex.Pattern): Overlay? {
        val label = screen().getByText(pattern).filter(Locator.FilterOptions().setVisible(true)).first()
        return text(label)?.let { Overlay(it, boxOf(label)) }
    }

    private fun text(locator: Locator): String? = locator.takeIf { it.isVisible }?.innerText()?.trim()

    private fun click(locator: Locator, touch: Boolean = false, force: Boolean = false) {
        if (touch) locator.tap(Locator.TapOptions().setTimeout(10_000.0))
        else locator.click(Locator.ClickOptions().setForce(force).setTimeout(10_000.0))
    }

    companion object {
        const val PATH = "/playback"
        const val WORKSPACE_PATH = "/api/workspace/playback"
        const val TITLE_EN = "Camera Playback"
        const val TITLE_VI = "Xem lại camera"
        private val DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        private val SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM")
        private val DATE_VALUE = Regex("""\d{2}/\d{2}/\d{4}""")
        private val HEADINGS = Regex("^(?:$TITLE_EN|$TITLE_VI)$").toPattern()
        private val TIMELINE_TITLE = Pattern.compile("timeline|dòng thời gian", Pattern.CASE_INSENSITIVE)
        private val RECORDING = Pattern.compile("save recordings?|recording (?:on|off)|lưu bản ghi|ghi hình", Pattern.CASE_INSENSITIVE)
        private val FARM_NAME = Pattern.compile("^(?:Farm|Trang trại|Trại)$", Pattern.CASE_INSENSITIVE)
        private const val SAMPLE_FRAME = """v => {
            const c = document.createElement('canvas');
            c.width = 64; c.height = 36;
            const ctx = c.getContext('2d');
            ctx.drawImage(v, 0, 0, c.width, c.height);
            try {
                const pixels = ctx.getImageData(0, 0, c.width, c.height).data;
                if (new Set(pixels).size <= 2) return null;
                // Chỉ trả dấu vân tay để trace không giữ ảnh camera.
                return String(pixels.reduce((h, p) => Math.imul(h ^ p, 16777619), 2166136261));
            } catch (e) { if (e.name === 'SecurityError') return null; throw e; }
        }"""
        private val DOWNLOAD = Pattern.compile("download|tải xuống", Pattern.CASE_INSENSITIVE)
        private val CLOCK = Regex("""\b\d{2}:\d{2}\b""")
        private val VIDEO_CLOCK = Regex("""^(?:\d{2}/\d{2}/\d{4}\s+)?\d{2}:\d{2}:\d{2}$""").toPattern()
        private val SPEED_LABEL = Regex("""\d+(?:\.\d+)?×""").toPattern()
        private val PROGRESS_TIME = Regex("""^\d{2}:\d{2}:\d{2}\s*/\s*\d{2}:\d{2}:\d{2}$""").toPattern()
        private val SEEK_AMOUNT = Regex("""[-+−]\s*\d+\s*(?:s|giây)""").toPattern()
        private const val DAYS = "button[name=day]:not(.day-outside)"
        private const val SLOT_BUTTON = "[data-slot=tooltip-trigger] > button[aria-label]"
    }
}
