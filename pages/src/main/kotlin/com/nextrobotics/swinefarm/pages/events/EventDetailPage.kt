package com.nextrobotics.swinefarm.pages.events

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.util.regex.Pattern

/** Trang chi tiết event `/events/<id>`: nút ← (link về /events), tiêu đề "Event <id>". */
class EventDetailPage(tab: Page? = null) : BasePage(tab) {

    data class Details(val severity: String, val status: String, val camera: String, val detectedAt: String)

    fun isEventHeadingVisible(): Boolean =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(EVENT_HEADING)).isVisible

    fun isEventHeadingVisible(code: String): Boolean =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName("Event $code").setExact(true)).isVisible

    fun details(): Details? {
        val section = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(INFORMATION).setExact(true))
            .locator("xpath=..")
        val fields = DETAIL_LABELS.map { label ->
            val value = section.getByText(label, Locator.GetByTextOptions().setExact(true))
                .locator("xpath=following-sibling::*[1]")
            if (!value.isVisible) return null
            value.innerText().trim().takeIf { it.isNotEmpty() } ?: return null
        }
        return Details(fields[0], fields[1], fields[2], fields[3])
    }

    fun isInformationVisible(vietnamese: Boolean): Boolean =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions()
            .setName(if (vietnamese) INFORMATION_VI else INFORMATION).setExact(true)).isVisible

    fun detectedAtText(): String? {
        val value = page.getByText(DETECTED_AT).locator("xpath=following-sibling::*[1]")
        return value.takeIf { it.isVisible }?.innerText()?.trim()
    }

    fun videoTimestamp(): String? = timestampOverlay().visibleText()

    fun resetToNewVisible(): Boolean =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(ACTIONS).setExact(true))
            .locator("xpath=..").getByText(RESET_TO_NEW)
            .filter(Locator.FilterOptions().setVisible(true)).first().isVisible

    fun copyLink(): String = page.url()

    fun openCopiedLink(link: String) {
        page.navigate(link)
    }

    fun back() {
        backButton().click()
    }

    /** Chờ path có dạng `/events/<id>`; trả id, null khi hết giờ. */
    fun waitForDetail(timeoutMs: Number = EnvConfig.defaultTimeoutMs): String? {
        waitUntil(timeoutMs) { DETAIL_PATH.matcher(currentPath()).matches() }
        return idFromPath()
    }

    fun idFromPath(): String? = DETAIL_PATH.matcher(currentPath()).let { if (it.matches()) it.group(1) else null }

    /** true khi nút ← (link về /events có icon, nằm trước tiêu đề) hiện trong [timeoutMs]. */
    fun hasBackButton(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(backButton(), timeoutMs)

    /**
     * Nút ←: link về /events có icon, không có chữ và không có title
     * (mục "AI Events" trên sidebar thu gọn có title, các link "View …" có chữ).
     */
    private fun backButton(): Locator =
        page.locator("a[href='/events']:not([title])")
            .filter(Locator.FilterOptions().setHas(page.locator("svg")))
            .filter(Locator.FilterOptions().setHasNot(page.getByText(Pattern.compile("\\S"))))
            .first()

    data class Moment(val title: String, val text: String, val dot: com.nextrobotics.swinefarm.core.utils.CssColor.Rgba?)
    data class Layout(val video: com.microsoft.playwright.options.BoundingBox?, val timeline: com.microsoft.playwright.options.BoundingBox?,
        val information: com.microsoft.playwright.options.BoundingBox?, val actions: com.microsoft.playwright.options.BoundingBox?)
    data class Playback(val duration: Double, val current: Double, val ended: Boolean, val ready: Int)
    data class VideoCover(
        val frame: com.microsoft.playwright.options.BoundingBox?,
        val recording: com.microsoft.playwright.options.BoundingBox?,
        val time: com.microsoft.playwright.options.BoundingBox?,
        val play: com.microsoft.playwright.options.BoundingBox?,
        val roundPlay: Boolean,
    )
    data class EvidenceObservation(val downloaded: Boolean, val openedTab: Boolean, val successfulSources: Set<String>)

    fun open(id: String) = navigate(EventsPage.PATH + "/" + java.net.URLEncoder.encode(id, Charsets.UTF_8))

    fun waitForContent(timeoutMs: Number): Boolean = appears(information(), timeoutMs)
    fun evidenceVisible(): Boolean = evidence().isVisible
    fun actionsVisible(): Boolean = actions().isVisible
    fun missingEvent(): Boolean = page.getByText(MISSING_EVENT).filter(Locator.FilterOptions().setVisible(true)).first().isVisible

    fun hasText(text: String): Boolean = page.getByText(text, Page.GetByTextOptions().setExact(true))
        .filter(Locator.FilterOptions().setVisible(true)).first().isVisible

    fun layout() = Layout(boxOf(evidence()), boxOf(timeline()), boxOf(information()), boxOf(actions()))
    fun evidenceBackground() = effectiveBackground(evidence())

    fun recordingColors(): EventsPage.Colors {
        val recording = recordingLabel()
        return EventsPage.Colors(effectiveBackground(recording), colorOf(recording, "color"))
    }

    fun videoCover(): VideoCover {
        val player = playButton()
        val round = player.isVisible && player.evaluate(
            """e => {
                const r = e.getBoundingClientRect(), radius = getComputedStyle(e).borderTopLeftRadius;
                const minimum = Math.min(r.width, r.height);
                const px = radius.endsWith('%') ? parseFloat(radius) / 100 * minimum : parseFloat(radius);
                return Math.abs(r.width - r.height) <= 2 && px >= minimum / 2 - 1;
            }""",
        ) == true
        return VideoCover(boxOf(evidence()), boxOf(recordingLabel()), boxOf(timestampOverlay()), boxOf(player), round)
    }

    fun informationHasIcon(label: String): Boolean = information().getByText(label, Locator.GetByTextOptions().setExact(true))
        .locator("xpath=following-sibling::*[1]").locator("svg").first().isVisible

    fun informationLabels(): List<String> = information().locator(":scope > div > div").all().mapNotNull { item ->
        item.locator("p,span,label").first().visibleText()
    }

    fun informationValue(label: String): String? = information().getByText(label, Locator.GetByTextOptions().setExact(true))
        .locator("xpath=following-sibling::*[1]").visibleText()

    fun actionNames(): List<String> = actions().getByRole(AriaRole.BUTTON).allInnerTexts().map(String::trim)
    fun actionBoxes() = actions().getByRole(AriaRole.BUTTON).all().map { boxOf(it) }
    fun clickAction(label: String) = action(label).click()
    fun actionDisabled(label: String): Boolean = action(label).isDisabled
    fun actionHasIcon(label: String): Boolean = action(label).locator("svg").first().isVisible
    fun actionBordered(label: String): Boolean = action(label).evaluate(
        "e => parseFloat(getComputedStyle(e).borderTopWidth) > 0",
    ) == true

    fun actionColors(label: String): EventsPage.Colors =
        EventsPage.Colors(colorOf(action(label), "background-color"), colorOf(action(label), "color"))

    fun statusIs(status: String): Boolean = details()?.status == status
    fun dialogVisible(): Boolean = page.getByRole(AriaRole.DIALOG).first().isVisible
    fun waitForStatus(status: String, timeoutMs: Number = 5_000): Boolean = waitUntil(timeoutMs) { statusIs(status) }

    fun timelineMoments(): List<Moment> = timeline().locator("ol > li").all().map { item ->
        val dot = item.locator("[class*=rounded-full]").first()
        Moment(
            item.locator("h4,p").first().visibleText().orEmpty(),
            item.innerText().trim(),
            if (dot.isVisible) effectiveBackground(dot) else null,
        )
    }

    fun timelineBoxes() = timeline().locator("ol > li").all().map { boxOf(it) }

    fun timelineConnectorColor(): com.nextrobotics.swinefarm.core.utils.CssColor.Rgba? {
        val line = timeline().locator("[class*='bg-gray-300'], [class*='border-gray-300']").first()
        if (!line.isVisible) return null
        return if ("border-gray-300" in line.getAttribute("class").orEmpty()) colorOf(line, "border-left-color")
            else colorOf(line, "background-color")
    }

    fun noteVisible(text: String): Boolean = notes().locator("p, [class*=whitespace-pre]").all().any { it.visibleText() == text }
    fun placeholderVisible(): Boolean = notes().getByText(EMPTY_NOTE).first().isVisible
    fun placeholderColor() = colorOf(notes().getByText(EMPTY_NOTE).first(), "color")
    fun noteEditorVisible(): Boolean = editor().isVisible

    fun noteControlsBelowEditor(vararg names: String): Boolean {
        val input = boxOf(editor()) ?: return false
        return names.all { name -> boxOf(action(name))?.let { it.y >= input.y + input.height - 1 } == true }
    }
    fun fillNote(text: String) = editor().fill(text)
    fun noteBorderColor() = colorOf(editor(), "border-color")

    fun durationText(): String? = evidence().getByText(DURATION).first().visibleText()
    fun playAvailable(): Boolean = playButton().isVisible
    fun play() = playButton().click()

    fun evidencePlaybackPosition(): Double? {
        val video = evidence().locator("video").first()
        return video.takeIf { it.isVisible }?.evaluate(
            """e => !e.error && !e.paused && !e.ended && e.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA &&
                e.videoWidth > 0 && e.getVideoPlaybackQuality().totalVideoFrames > 0 ? e.currentTime : null"""
        )?.let { (it as? Number)?.toDouble() }
    }

    fun playback(): Playback? {
        val video = evidence().locator("video").first()
        if (!video.isVisible) return null
        val values = video.evaluate(
            """e => [Number.isFinite(e.duration) ? e.duration : 0, e.currentTime, e.ended, e.readyState]""",
        ) as List<*>
        return Playback((values[0] as Number).toDouble(), (values[1] as Number).toDouble(), values[2] == true,
            (values[3] as Number).toInt())
    }

    data class VideoClockFrame(val second: Double, val png: ByteArray)

    /** Pixel lấy trực tiếp từ video giải mã, tách khỏi lớp phủ của ứng dụng. */
    fun videoClockFrame(crop: List<Double>): VideoClockFrame? {
        val video = evidence().locator("video").first()
        if (!video.isVisible) return null
        val frame = video.evaluate(
            """(video, [x, y, width, height]) => {
                if (video.readyState < 2 || !video.videoWidth || !video.videoHeight) return null;
                const w = Math.ceil(width * video.videoWidth), h = Math.ceil(height * video.videoHeight);
                const canvas = document.createElement('canvas');
                canvas.width = w * 2;
                canvas.height = h * 2;
                const context = canvas.getContext('2d');
                if (!context) return null;
                try {
                    context.drawImage(video, x * video.videoWidth, y * video.videoHeight, w, h,
                        0, 0, canvas.width, canvas.height);
                    return [video.currentTime, canvas.toDataURL('image/png').split(',')[1]];
                } catch (error) {
                    if (error.name === 'SecurityError') return null;
                    throw error;
                }
            }""", crop,
        ) as? List<*> ?: return null
        val second = (frame.getOrNull(0) as? Number)?.toDouble() ?: return null
        val image = frame.getOrNull(1) as? String ?: return null
        return VideoClockFrame(second, java.util.Base64.getDecoder().decode(image))
    }

    fun timelineLastIsMuted(): Boolean {
        val label = timeline().locator("ol > li").last().locator("h4,p").first()
        return label.isVisible && colorOf(label, "color").isGray
    }

    /** Đọc nhãn và giá trị trong cùng khối, từ các cặp DOM riêng biệt đang hiển thị. */
    fun analysisFields(heading: String, labels: List<String>): Map<String, String>? {
        val title = page.getByText(heading, Page.GetByTextOptions().setExact(true))
            .filter(Locator.FilterOptions().setVisible(true))
        if (title.count() != 1) return null
        val values = title.evaluate(
            """(title, labels) => {
                const isVisible = e => e?.getClientRects().length > 0 &&
                    getComputedStyle(e).visibility === 'visible' && getComputedStyle(e).opacity !== '0';
                const text = e => e.innerText?.trim();
                for (let section = title.parentElement; section && section !== document.body; section = section.parentElement) {
                    const rows = labels.map(label => [...section.querySelectorAll('*')].filter(e =>
                        e.children.length === 0 && text(e) === label && isVisible(e)));
                    if (rows.some(matches => matches.length !== 1)) continue;
                    const cells = rows.map(([label]) => {
                        const next = label.nextElementSibling ?? label.parentElement.nextElementSibling;
                        return section.contains(next) && isVisible(next) ? next : null;
                    });
                    if (cells.some(cell => !cell) || new Set(cells).size !== labels.length) continue;
                    return cells.map(text);
                }
                return null;
            }""", labels,
        ) as? List<*> ?: return null
        return labels.zip(values.map { it as? String ?: return null }).toMap()
    }

    fun statusControlsVisible(): Boolean = matchingActions(STATUS_ACTIONS).isVisible

    fun noteCanBeEdited(): Boolean = actions().getByRole(
        AriaRole.BUTTON, Locator.GetByRoleOptions().setName(NOTE_ACTIONS),
    ).filter(Locator.FilterOptions().setVisible(true)).all().any { it.isEnabled }

    private fun matchingActions(names: Pattern): Locator =
        actions().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(names))
            .filter(Locator.FilterOptions().setVisible(true)).first()

    fun technicalErrorVisible(): Boolean = page.getByText(TECHNICAL_ERROR)
        .filter(Locator.FilterOptions().setVisible(true)).first().isVisible

    fun evidenceSourceLoaded(observation: EvidenceObservation, source: String): Boolean =
        page.evaluate("path => new URL(path, location.href).href", source) in observation.successfulSources

    fun observeEvidence(action: () -> Unit): EvidenceObservation {
        var downloaded = false
        var openedTab = false
        val sources = mutableSetOf<String>()
        val download = java.util.function.Consumer<com.microsoft.playwright.Download> { downloaded = true }
        val newTab = java.util.function.Consumer<Page> { openedTab = true }
        val loaded = java.util.function.Consumer<com.microsoft.playwright.Response> { response ->
            if (response.ok() && response.request().resourceType() in EVIDENCE_RESOURCES) {
                var request: com.microsoft.playwright.Request? = response.request()
                while (request != null) {
                    sources.add(request.url())
                    request = request.redirectedFrom()
                }
            }
        }
        val context = page.context()
        page.onDownload(download)
        context.onPage(newTab)
        page.onResponse(loaded)
        try {
            action()
            return EvidenceObservation(downloaded, openedTab, sources.toSet())
        } finally {
            page.offDownload(download)
            context.offPage(newTab)
            page.offResponse(loaded)
        }
    }

    fun contentFitsViewport(): Boolean = page.evaluate(
        """() => {
            const source = document.querySelector('.aspect-video');
            if (!source) return false;
            const containers = [source, ...[...document.querySelectorAll('h3')].map(e => e.parentElement)];
            const rects = containers.map(e => e.getBoundingClientRect());
            if (rects.some(r => r.width <= 0 || r.left < -1 || r.right > innerWidth + 1)) return false;
            return containers.every(box => [...box.querySelectorAll('p, h3, span, button')].every(e => {
                const r = e.getBoundingClientRect(), b = box.getBoundingClientRect();
                return !r.width || (r.left >= b.left - 1 && r.right <= b.right + 1);
            }));
        }""",
    ) == true

    fun textDoesNotOverlap(): Boolean = page.evaluate(
        """() => {
            const panels = [...document.querySelectorAll('h3')].map(heading => heading.parentElement);
            if (panels.length < 3) return false;
            const rectangles = [];
            for (const panel of new Set(panels)) {
                const walker = document.createTreeWalker(panel, NodeFilter.SHOW_TEXT);
                while (walker.nextNode()) {
                    const node = walker.currentNode;
                    if (!node.textContent.trim() || getComputedStyle(node.parentElement).visibility === 'hidden') continue;
                    const range = document.createRange();
                    range.selectNodeContents(node);
                    for (const rect of range.getClientRects()) {
                        if (rect.width > 0 && rect.height > 0) rectangles.push(rect);
                    }
                }
            }
            return rectangles.length > 0 && rectangles.every((a, index) =>
                rectangles.slice(index + 1).every(b =>
                    Math.min(a.right, b.right) - Math.max(a.left, b.left) <= 2 ||
                    Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top) <= 2));
        }""",
    ) == true

    private fun Locator.visibleText(): String? = if (isVisible) innerText().trim() else null

    private fun evidence(): Locator = page.locator(".aspect-video").first()
    private fun recordingLabel(): Locator = evidence().getByText(RECORDING).first()
    private fun timestampOverlay(): Locator = evidence().locator(".absolute.top-4.right-4").first()
    private fun information(): Locator = section(Pattern.compile("^(Event information|Thông tin sự kiện)$", Pattern.CASE_INSENSITIVE))
    private fun actions(): Locator = section(Pattern.compile("^(Actions|Thao tác)$", Pattern.CASE_INSENSITIVE))
    private fun timeline(): Locator = section(Pattern.compile("^(Event timeline|Diễn biến sự kiện)$", Pattern.CASE_INSENSITIVE))

    private fun section(name: Pattern): Locator =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(name)).locator("xpath=..")

    private fun action(label: String): Locator =
        actions().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true))

    private fun notes(): Locator = actions().locator(":scope > div").last()
    private fun editor(): Locator = actions().locator("textarea")
    private fun playButton(): Locator = evidence().getByRole(AriaRole.BUTTON).first()

    companion object {
        private val RECORDING = Pattern.compile("RECORDING|ĐANG GHI", Pattern.CASE_INSENSITIVE)
        private val STATUS_ACTIONS = Pattern.compile("^(Resolve|Resolved|False Positive|Mark as False Positive|Reset to New)$", Pattern.CASE_INSENSITIVE)
        private val NOTE_ACTIONS = Pattern.compile("^(Note|Edit Note|Add Note)$", Pattern.CASE_INSENSITIVE)
        private val EVIDENCE_RESOURCES = setOf("media", "fetch", "xhr", "other")
        private val DURATION = Pattern.compile("Duration|Thời lượng", Pattern.CASE_INSENSITIVE)
        private val TECHNICAL_ERROR = Pattern.compile("TypeError|ReferenceError|Internal Server Error|stack trace", Pattern.CASE_INSENSITIVE)
        private val MISSING_EVENT = Pattern.compile("Event not found|Không tìm thấy sự kiện", Pattern.CASE_INSENSITIVE)
        private val EMPTY_NOTE = Pattern.compile("No notes?(?: yet| added)?|Chưa có ghi chú", Pattern.CASE_INSENSITIVE)

        private val EVENT_HEADING = Pattern.compile("^Event EVT-[A-Za-z0-9-]+$")
        private val DETECTED_AT = Pattern.compile("^(Detected at|Phát hiện lúc|Thời điểm phát hiện|Thời gian phát hiện)$", Pattern.CASE_INSENSITIVE)
        private val RESET_TO_NEW = Pattern.compile("^(Reset to New|Đặt lại về Mới)$", Pattern.CASE_INSENSITIVE)
        private const val ACTIONS = "Actions"
        private const val INFORMATION = "Event information"
        private const val INFORMATION_VI = "Thông tin sự kiện"
        private val DETAIL_LABELS = listOf("Severity", "Status", "Camera", "Detected At")
        private val DETAIL_PATH: Pattern = Pattern.compile("^/events/([^/]+)$")
    }
}
