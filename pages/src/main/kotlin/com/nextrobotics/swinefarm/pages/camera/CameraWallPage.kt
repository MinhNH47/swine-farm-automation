package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.util.regex.Pattern

class CameraWallPage(tab: Page? = null) : BasePage(tab) {

    enum class Status { STREAMING, OFFLINE, PENDING, ERROR }

    data class Tile(val name: String, val location: String, val status: Status, val playbackPosition: Double? = null)

    /**
     * Đọc tile trong grid sau khi tải cấu hình camera. Tile online chỉ sẵn sàng khi video có dữ liệu
     * hiển thị. Camera đã offline có tile riêng và có thể hoàn toàn không render video.
     */
    fun tiles(): List<Tile> {
        val raw = cameraTiles().evaluateAll(TILE_OBSERVATIONS) as List<*>
        return raw.map { record ->
            val fields = record as Map<*, *>
            Tile(fields["name"] as String, fields["location"] as String, Status.valueOf(fields["status"] as String),
                (fields["position"] as? Number)?.toDouble())
        }.sortedWith(compareBy(Tile::name, Tile::location))
    }

    enum class Mode(val icon: String) {
        GRID("svg.lucide-grid-3x3"), LIST("svg.lucide-list"),
    }

    data class Metric(val label: String, val number: Int?, val bounds: BoundingBox?)
    data class ViewStyle(val group: CssColor.Rgba, val selected: CssColor.Rgba, val icon: CssColor.Rgba, val otherIcon: CssColor.Rgba)
    data class TileLayout(val image: BoundingBox?, val badge: BoundingBox?, val state: BoundingBox?,
                          val play: BoundingBox?, val clock: BoundingBox?, val expand: BoundingBox?)
    data class Footer(val lines: List<String>, val locationIcon: Boolean, val locationColor: CssColor.Rgba?)
    data class BadgeStyle(val background: CssColor.Rgba, val text: CssColor.Rgba, val dot: CssColor.Rgba?)
    data class Row(val cameraId: String, val status: String, val alertText: String, val alertIcon: Boolean)
    data class ClockSample(val epochMs: Long, val text: String)
    data class AlertStyle(val label: BoundingBox?, val state: BoundingBox?, val triangle: Boolean,
                          val background: CssColor.Rgba?, val text: CssColor.Rgba?, val redBorder: Boolean)

    fun headingVisible(vi: Boolean = false): Boolean = heading(vi).isVisible

    fun subtitle(): String? = headingArea().locator("p").first().textIfVisible()

    fun titleBox(): BoundingBox? = boxOf(heading())
    fun subtitleBox(): BoundingBox? = visibleBox(headingArea().locator("p").first())
    fun filterBox(): BoundingBox? = visibleBox(filter())
    fun modeGroupBox(): BoundingBox? = visibleBox(modeGroup())
    fun filterCount(): Int = content().locator("select:visible, [role='combobox']:visible").count()

    fun selectedFilter(): String? = filter().takeIf { it.isVisible }?.evaluate("e => e.selectedOptions[0]?.textContent.trim()") as? String
    fun openFilter() = filter().click()
    fun filterLabels(): List<String> = filter().locator("option").allTextContents().map(String::trim)
    fun closeFilter() = filter().press("Escape")
    fun selectFilter(label: String) { filter().selectOption(SelectOption().setLabel(label)) }

    fun modeControlCount(): Int = modeGroup().locator("button:visible").count()
    fun selectMode(mode: Mode) = modeButton(mode).click()
    fun modeStyle(mode: Mode): ViewStyle {
        val otherMode = if (mode == Mode.GRID) Mode.LIST else Mode.GRID
        return ViewStyle(
            colorOf(modeGroup(), BACKGROUND), colorOf(modeButton(mode), BACKGROUND),
            colorOf(modeButton(mode).locator(mode.icon), FOREGROUND),
            colorOf(modeButton(otherMode).locator(otherMode.icon), FOREGROUND),
        )
    }

    fun metrics(): List<Metric> = metricCards().all().map { card ->
        Metric(card.locator(":scope > p").innerText().trim(), card.locator(":scope > h3").innerText().trim().toIntOrNull(), boxOf(card))
    }

    fun metricColors(): List<CssColor.Rgba> = metricCards().all().map { colorOf(it.locator(":scope > h3"), FOREGROUND) }

    fun gridVisible(): Boolean = grid().isVisible
    fun gridColumns(): Int? = grid().takeIf { it.isVisible }?.evaluate(
        "e => getComputedStyle(e).gridTemplateColumns.trim().split(/\\s+/).length",
    )?.let { (it as Number).toInt() }
    fun gridBounds(): List<BoundingBox?> = wallTiles().all().map(::boxOf)
    fun tileCount(): Int = wallTiles().count()
    fun imageColors(): List<CssColor.Rgba> = wallTiles().all().map { effectiveBackground(surface(it)) }
    fun gridStatusLabels(): List<String?> = wallTiles().all().map { stateBadge(it).textIfVisible() }
    fun gridFooters(): List<Footer> = wallTiles().all().map(::footer)
    fun gridText(): String = grid().innerText()

    fun alertStyle(name: String, zone: String?, label: String = "Alert"): AlertStyle {
        val tile = wallTile(name, zone)
        val badge = surface(tile).getByText(label, Locator.GetByTextOptions().setExact(true))
        val bounds = visibleBox(badge)
        val edges = if (tile.isVisible) tile.evaluate(ALERT_EDGES) as List<*> else emptyList<Any>()
        val redBorder = edges.filterIsInstance<String>().any { colorOf(tile, it).isRed }
        val triangle = bounds != null && badge.locator(WARNING_ICON).or(badge.locator("..").locator(WARNING_ICON)).first().isVisible
        return AlertStyle(bounds, visibleBox(stateBadge(tile)), triangle,
            bounds?.let { effectiveBackground(badge) }, bounds?.let { colorOf(badge, FOREGROUND) }, redBorder)
    }

    /** Đọc nhãn và viền của cùng một ô trong cùng lần cập nhật DOM. */
    fun alertMatches(name: String, zone: String?, active: Boolean): Boolean {
        val snapshot = wallTile(name, zone).evaluateAll(ALERT_SNAPSHOT) as? Map<*, *> ?: return false
        val hasLabel = snapshot["label"] == true
        val red = (snapshot["edges"] as List<*>).any { CssColor.toRgba(it).isRed }
        return hasLabel == active && red == active
    }

    fun tileVisible(name: String, zone: String?): Boolean = wallTile(name, zone).isVisible
    fun tileBadge(name: String, zone: String?): String? = stateBadge(wallTile(name, zone)).textIfVisible()
    fun tileBadgeDotVisible(name: String, zone: String?): Boolean = badgeDot(stateBadge(wallTile(name, zone))).isVisible
    fun tileSignal(name: String, zone: String?): String? = signal(wallTile(name, zone)).textIfVisible()
    fun tileClock(name: String, zone: String?): String? = clock(wallTile(name, zone)).textIfVisible()
    fun tileFooter(name: String, zone: String?): Footer = footer(wallTile(name, zone))
    fun stateColor(name: String, zone: String?): CssColor.Rgba? =
        stateDot(wallTile(name, zone)).takeIf { it.isVisible }?.let { colorOf(it, BACKGROUND) }

    fun badgeStyle(name: String, zone: String?): BadgeStyle {
        val badge = stateBadge(wallTile(name, zone))
        val dot = badgeDot(badge).takeIf { it.isVisible }
        return BadgeStyle(colorOf(badge, BACKGROUND), colorOf(badge, FOREGROUND), dot?.let { colorOf(it, BACKGROUND) })
    }

    fun noSignalColor(name: String, zone: String?): CssColor.Rgba = colorOf(signal(wallTile(name, zone)), FOREGROUND)
    fun noSignalIconBox(name: String, zone: String?): BoundingBox? = visibleBox(
        surface(wallTile(name, zone)).locator("svg.lucide-wifi-off, svg.lucide-signal-zero, svg.lucide-video-off").first(),
    )
    fun noSignalTextBox(name: String, zone: String?): BoundingBox? = visibleBox(signal(wallTile(name, zone)))

    fun tileLayout(name: String, zone: String?): TileLayout {
        val tile = wallTile(name, zone)
        return TileLayout(visibleBox(surface(tile)), visibleBox(stateBadge(tile)), visibleBox(stateDot(tile)),
            visibleBox(playButton(tile)), visibleBox(clock(tile)), visibleBox(expandButton(tile)))
    }

    fun hasPlay(name: String, zone: String?): Boolean = playButton(wallTile(name, zone)).isVisible
    fun tapPlay(name: String) = playButton(wallTile(name, null)).tap()

    fun clickPlay(name: String, zone: String?, timeoutMs: Number) =
        playButton(wallTile(name, zone)).click(Locator.ClickOptions().setTimeout(timeoutMs.toDouble()))

    fun clickImage(name: String, zone: String?) {
        val image = surface(wallTile(name, zone))
        val size = image.evaluate("e => [e.clientWidth / 2, e.clientHeight / 2]") as List<*>
        image.click(Locator.ClickOptions().setPosition((size[0] as Number).toDouble(), (size[1] as Number).toDouble()))
    }

    fun playbackPosition(name: String, zone: String?): Double? =
        (video(wallTile(name, zone)).takeIf { it.isVisible }?.evaluate(PLAYBACK_POSITION) as? Number)?.toDouble()

    fun observeNewTabs(): () -> Int {
        var opened = 0
        page.context().onPage { opened++ }
        return { opened }
    }

    fun sampleClock(name: String, zone: String?, durationMs: Long): List<ClockSample> {
        val samples = clock(wallTile(name, zone)).evaluate(CLOCK_SAMPLES, durationMs) as List<*>
        return samples.map { sample ->
            val fields = sample as List<*>
            ClockSample((fields[0] as Number).toLong(), fields[1] as String)
        }
    }

    fun expandTile(name: String, zone: String?) = expandButton(wallTile(name, zone)).click()
    fun modalVisible(): Boolean = modal().isVisible
    fun modalText(): List<String> = modal().innerText().lines().map(String::trim).filter(String::isNotEmpty)
    fun modalTopLeftText(): List<String> = (modal().evaluate(MODAL_TOP_LEFT) as List<*>).filterIsInstance<String>()
    fun modalBadgeDotVisible(label: String): Boolean {
        val badge = modal().locator("span.rounded-full").locator("..")
            .filter(Locator.FilterOptions().setHasText(exactPattern(label)))
        val dot = badgeDot(badge).filter(Locator.FilterOptions().setVisible(true)).first()
        return dot.isVisible && dot.evaluate("e => e.checkVisibility({ opacityProperty: true, visibilityProperty: true })") == true
    }
    private fun closeButton() = modal().locator("button:has(svg.lucide-x)")
    fun closeWithX() = closeButton().click()
    fun clickOutside(): Boolean {
        val point = modal().evaluate("""e => {
            const x = [2, innerWidth / 2, innerWidth - 3];
            const y = [2, innerHeight / 2, innerHeight - 3];
            return x.flatMap(left => y.map(top => [left, top]))
                .find(([left, top]) => document.elementFromPoint(left, top) === e) ?? null;
        }""") as? List<*> ?: return false
        page.mouse().click((point[0] as Number).toDouble(), (point[1] as Number).toDouble())
        return true
    }
    fun modalPosition(): Double? = (modal().locator("video").first().takeIf { it.isVisible }
        ?.evaluate(PLAYBACK_POSITION) as? Number)?.toDouble()

    fun modalFits(): Boolean = modal().evaluate("""e => {
        const parts = [...e.children, ...e.querySelectorAll('video, button')]
            .filter(n => n.getClientRects().length && getComputedStyle(n).visibility === 'visible');
        if (!parts.length || e.scrollWidth > e.clientWidth + 1 || e.scrollHeight > e.clientHeight + 1) return false;
        return parts.every(n => {
            const r = n.getBoundingClientRect();
            return r.top >= -1 && r.left >= -1 && r.right <= innerWidth + 1 && r.bottom <= innerHeight + 1;
        });
    }""") == true

    private fun modalLabel(text: String) = modal().getByText(text, Locator.GetByTextOptions().setExact(true)).first()
    fun modalLabelBox(text: String) = visibleBox(modalLabel(text))
    fun modalLabelColor(text: String) = colorOf(modalLabel(text), "color")
    fun modalCloseBox() = visibleBox(closeButton())
    fun modalVideoBox() = visibleBox(modal().locator("video").first())
    fun darkBackdrop(): Boolean = page.evaluate("""() => {
        const e = document.elementFromPoint(2,2);
        if (!e) return false;
        const c = getComputedStyle(e).backgroundColor.match(/[\d.]+/g)?.map(Number);
        return !!c && c.slice(0,3).every(v => v < 90) && (c[3] ?? 1) > 0;
    }""") == true

    private fun cameraCells(id: String) = table().locator("tbody tr").filter(
        Locator.FilterOptions().setHas(page.getByText(id, Page.GetByTextOptions().setExact(true))),
    ).locator("td")
    private fun eye(id: String) = cameraCells(id).nth(4).locator("button:has(svg.lucide-eye)")
    fun openListCamera(id: String) = eye(id).click()
    fun hasEye(id: String): Boolean = eye(id).isVisible
    fun zoneLines(id: String): List<String> = cameraCells(id).nth(1).innerText().lines().map(String::trim)
    fun zoneIsSecondary(id: String, name: String, zone: String): Boolean = cameraCells(id).nth(1).evaluate(
        """(cell, args) => {
            const nodes = [...cell.querySelectorAll('*')].filter(n => n.getClientRects().length);
            const name = nodes.find(n => n.innerText?.trim() === args[0]);
            const zone = nodes.find(n => n.innerText?.trim() === args[1]);
            if (!name || !zone || name === zone) return false;
            return zone.getBoundingClientRect().top >= name.getBoundingClientRect().bottom - 1 &&
                (parseFloat(getComputedStyle(zone).fontSize) < parseFloat(getComputedStyle(name).fontSize) ||
                    getComputedStyle(zone).color !== getComputedStyle(name).color);
        }""", listOf(name, zone),
    ) == true
    fun statusDot(id: String) = colorOf(cameraCells(id).nth(2).locator(".rounded-full").first(), "background-color")
    fun fixedWidthId(id: String): Boolean = cameraCells(id).first().evaluate(
        """(e, id) => {
            const nodes = [e, ...e.querySelectorAll('*')].filter(t => t.innerText?.trim() === id);
            const text = nodes.at(-1);
            return text != null && /mono/i.test(getComputedStyle(text).fontFamily);
        }""", id,
    ) == true
    fun headerColors() = table().getByRole(AriaRole.COLUMNHEADER).all().map { colorOf(it, "color") }

    fun closeModal() = page.keyboard().press("Escape")

    fun tableVisible(): Boolean = table().isVisible
    fun tableHeaders(): List<String> = table().getByRole(AriaRole.COLUMNHEADER).allInnerTexts().map(String::trim)
    fun tableRows(): List<Row> = table().locator("tbody > tr").filter(
        Locator.FilterOptions().setHas(page.locator("td:nth-child(5)")),
    ).all().map { row ->
        val cells = row.getByRole(AriaRole.CELL)
        val alert = cells.nth(3)
        Row(cells.nth(0).innerText().trim(), cells.nth(2).innerText().trim(), alert.innerText().trim(),
            alert.locator(WARNING_ICON).first().isVisible)
    }

    fun visibleUiText(): List<String> {
        val wall = content()
        val text = wall.evaluate(VISIBLE_UI_TEXT) as List<*>
        return text.filterIsInstance<String>() + controlLabels(wall)
    }

    fun modalControlLabels(): List<String> = controlLabels(modal())

    private fun heading(vi: Boolean = false): Locator =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(if (vi) TITLE_VI else TITLE_EN).setExact(true))

    private fun headingArea(): Locator = heading().or(heading(vi = true)).locator("..")
    private fun content(): Locator = headingArea().locator("xpath=../..")
    private fun filter(): Locator = content().locator("select").first()
    private fun modeGroup(): Locator = modeButton(Mode.GRID).locator("..")
    private fun modeButton(mode: Mode): Locator = content().locator("button:has(${mode.icon})")
    private fun metricCards(): Locator =
        content().locator(":scope > .grid > div").filter(Locator.FilterOptions().setHas(page.locator("h3")))
    private fun grid(): Locator = content().locator(":scope > .grid[class~='grid-cols-1']")
    private fun wallTiles(): Locator = grid().locator(":scope > div").filter(Locator.FilterOptions().setHas(page.locator(".aspect-video")))
    private fun wallTile(name: String, zone: String?): Locator {
        val byName = wallTiles().filter(Locator.FilterOptions().setHas(exactText("p.truncate", name)))
        return if (zone == null) byName else byName.filter(Locator.FilterOptions().setHas(exactText("span.truncate", zone)))
    }

    private fun surface(tile: Locator): Locator = tile.locator(":scope > .aspect-video")
    private fun stateBadge(tile: Locator): Locator = surface(tile).locator(":scope > .absolute.top-2.left-2")
    private fun badgeDot(badge: Locator): Locator = badge.locator("span.rounded-full")
    private fun stateDot(tile: Locator): Locator = surface(tile).locator(":scope > .absolute.top-2.right-2.rounded-full")
    private fun playButton(tile: Locator): Locator = surface(tile).locator("button:has(svg.lucide-play)")
    private fun video(tile: Locator): Locator = surface(tile).locator("video")
    private fun signal(tile: Locator): Locator = surface(tile).locator("p, span").filter(
        Locator.FilterOptions().setHasText(Pattern.compile("^(?:No Signal|Không có tín hiệu)$")),
    ).first()
    private fun clock(tile: Locator): Locator = surface(tile).locator("span.font-mono")
    private fun expandButton(tile: Locator): Locator = surface(tile).locator("button:has(svg.lucide-maximize-2)")
    private fun footer(tile: Locator): Footer {
        val footer = tile.locator(":scope > div:not(.aspect-video)")
        val location = footer.locator("span.truncate")
        return Footer(footer.innerText().lines().map(String::trim).filter(String::isNotEmpty),
            footer.locator("svg.lucide-map-pin").isVisible, location.takeIf { it.isVisible }?.let { colorOf(it, FOREGROUND) })
    }

    private fun modal(): Locator = page.getByRole(AriaRole.DIALOG).or(
        page.locator(".fixed.inset-0.z-50.flex.items-center.justify-center"),
    ).filter(Locator.FilterOptions().setVisible(true)).last()
    private fun table(): Locator = content().getByRole(AriaRole.TABLE)
    private fun visibleBox(locator: Locator): BoundingBox? = locator.takeIf { it.isVisible }?.let(::boxOf)
    private fun Locator.textIfVisible(): String? = takeIf { it.isVisible }?.innerText()?.trim()
    private fun exactText(selector: String, text: String): Locator = page.locator(selector).filter(
        Locator.FilterOptions().setHasText(exactPattern(text)),
    )

    private fun exactPattern(text: String): Pattern {
        val literal = REGEX_SPECIAL.replace(text) { "\\${it.value}" }
        return Pattern.compile("^\\s*$literal\\s*$")
    }
    private fun controlLabels(root: Locator): List<String> = root.locator("button:visible").all().flatMap { button ->
        listOfNotNull(button.getAttribute("title"), button.getAttribute("aria-label")).filter(String::isNotBlank)
    }

    private fun cameraTiles(): Locator =
        page.locator("div.grid")
            .filter(Locator.FilterOptions().setHas(page.getByRole(
                AriaRole.BUTTON, Page.GetByRoleOptions().setName(EXPAND_TILE).setExact(true),
            )))
            .last()
            .locator(":scope > div")

    companion object {
        private const val WARNING_ICON = "svg.lucide-triangle-alert, svg.lucide-alert-triangle, svg[data-lucide='triangle-alert']"
        private const val MODAL_TOP_LEFT = """root => {
            const video = root.querySelector('video');
            if (!video) return [];
            const frame = video.getBoundingClientRect();
            const range = document.createRange();
            const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
            const text = [];
            for (let node = walker.nextNode(); node; node = walker.nextNode()) {
                const value = node.data.trim();
                if (!value || getComputedStyle(node.parentElement).visibility !== 'visible') continue;
                range.selectNodeContents(node);
                const bounds = range.getBoundingClientRect();
                if (bounds.width && bounds.height && bounds.x + bounds.width / 2 < frame.x + frame.width / 2 &&
                    bounds.y < frame.y + frame.height / 4) text.push(value);
            }
            return text;
        }"""
        private const val ALERT_EDGES = """e => {
            const css = getComputedStyle(e);
            const result = [];
            if (css.borderTopStyle !== 'none' && parseFloat(css.borderTopWidth) > 0) result.push('border-top-color');
            if (css.outlineStyle !== 'none' && parseFloat(css.outlineWidth) > 0) result.push('outline-color');
            const ring = css.getPropertyValue('--tw-ring-shadow').trim();
            if (css.boxShadow !== 'none' && ring && ring !== '0 0 #0000') result.push('--tw-ring-color');
            return result;
        }"""
        private const val ALERT_SNAPSHOT = """tiles => {
            if (tiles.length !== 1 || !tiles[0].getClientRects().length) return null;
            ${CssColor.TO_RGBA_FN}
            const tile = tiles[0], css = getComputedStyle(tile);
            const label = [...tile.querySelectorAll(':scope > .aspect-video *')].some(el =>
                el.textContent.trim() === 'Alert' && el.getClientRects().length > 0 &&
                getComputedStyle(el).visibility === 'visible');
            const edges = ($ALERT_EDGES)(tile).map(prop => toRgba(css.getPropertyValue(prop)));
            return {label, edges};
        }"""
        const val PATH = "/camera-wall"
        const val TITLE_EN = "Camera Wall"
        const val TITLE_VI = "Màn hình camera"
        private const val BACKGROUND = "background-color"
        private const val FOREGROUND = "color"
        private val REGEX_SPECIAL = Regex("""[\\.^$|?*+(){}\[\]]""")
        private const val VISIBLE_UI_TEXT = """root => {
            const cameraData = [...root.querySelectorAll(
                ".aspect-video + div p.truncate, .aspect-video + div span.truncate, table tbody tr > td:nth-child(-n+2)"
            )];
            const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
            const range = document.createRange();
            const labels = [];
            for (let node = walker.nextNode(); node; node = walker.nextNode()) {
                const owner = node.parentElement;
                const text = node.data.trim();
                if (!text || owner.closest("select") || cameraData.some(data => data.contains(owner))) continue;
                if (!owner.checkVisibility({ opacityProperty: true, visibilityProperty: true })) continue;
                range.selectNodeContents(node);
                if ([...range.getClientRects()].some(rect => rect.width > 0 && rect.height > 0)) labels.push(text);
            }
            return labels;
        }"""
        private const val PLAYBACK_POSITION = """video =>
            video.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA && video.videoWidth > 0 && video.videoHeight > 0 &&
                !video.paused && !video.ended && !video.error && video.getVideoPlaybackQuality().totalVideoFrames > 0
                ? video.currentTime : null
        """
        private const val CLOCK_SAMPLES = """(clock, duration) => new Promise(resolve => {
            const samples = [];
            function sample() {
                const text = clock.isConnected ? clock.innerText.trim() : "";
                if (text !== samples.at(-1)?.[1]) samples.push([Date.now(), text]);
            }
            sample();
            const timer = setInterval(sample, 50);
            setTimeout(() => { clearInterval(timer); sample(); resolve(samples); }, duration);
        })"""
        private const val EXPAND_TILE = "Expand"
        private const val TILE_OBSERVATIONS = """cards => cards.map(card => {
            const name = card.querySelector("p.truncate")?.innerText.trim() ?? "";
            const location = card.querySelector("span.truncate")?.innerText.trim() ?? "";
            const labels = card.innerText.split(/\r?\n/).map(line => line.trim())
                .filter(line => line && line !== name && line !== location);
            const video = card.querySelector("video");
            const error = video?.error || labels.some(line =>
                /^(?:error\b|connection (?:error|failed)|stream (?:error|unavailable|failed)|failed to (?:load|connect)|whep (?:error|failed))/i.test(line));
            const offline = labels.some(line => /^(?:offline|no signal)$/i.test(line));
            const streaming = video && video.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA;
            const status = error ? "ERROR" : offline ? "OFFLINE" : streaming ? "STREAMING" : "PENDING";
            return {name, location, status, position: video ? ($PLAYBACK_POSITION)(video) : null};
        })"""
    }
}
