package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

class CameraWallPage : BasePage() {

    enum class Status { STREAMING, OFFLINE, PENDING, ERROR }

    data class Tile(val name: String, val location: String, val status: Status)

    /**
     * Đọc tile trong grid sau khi tải cấu hình camera. Tile online chỉ sẵn sàng khi video có dữ liệu
     * hiển thị. Camera đã offline có tile riêng và có thể hoàn toàn không render video.
     */
    fun tiles(): List<Tile> {
        val raw = cameraTiles().evaluateAll(TILE_OBSERVATIONS) as List<*>
        return raw.map { record ->
            val fields = record as Map<*, *>
            Tile(fields["name"] as String, fields["location"] as String, Status.valueOf(fields["status"] as String))
        }.sortedWith(compareBy(Tile::name, Tile::location))
    }

    private fun cameraTiles(): Locator =
        page.locator("div.grid")
            .filter(Locator.FilterOptions().setHas(page.getByRole(
                AriaRole.BUTTON, Page.GetByRoleOptions().setName(EXPAND_TILE).setExact(true),
            )))
            .last()
            .locator(":scope > div")

    companion object {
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
            return {name, location, status};
        })"""
    }
}
