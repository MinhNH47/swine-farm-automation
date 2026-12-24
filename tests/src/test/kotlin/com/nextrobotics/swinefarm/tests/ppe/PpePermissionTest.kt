package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.START
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Tab
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class PpePermissionTest : PpeConfigSupport() {

    @Test
    @Tag("TCPPE_016") @Tag("SecurityPermissionCase")
    @DisplayName("TCPPE_016 Operator xem được trang và cấu hình; các nút bật pipeline, lưu vùng, sửa màu bị khóa, API ghi trả 403")
    fun TCPPE_016() {
        val camera = dedicatedCamera()
        keepStopped(camera)
        keepZone(camera)
        keepSets(camera)
        val zoneBefore = savedZone(camera, 1)
        val setsBefore = savedSets(camera, 1)
        val libraryBefore = library(1)
        open(Role.OPERATOR)
        assertEquals(Tab.entries.map { it.en }, ppe.tabs().map { it.text }, "Bước 1: 2 tab")
        select(camera, 2)

        assertLocked(ppe.buttonState(START), START, 3)
        assertNoWrite(3, START) { issueStart { ppe.pressButton(START) } }
        assertEquals(PipelineState.STOPPED, pipeline(camera.code, 3), "Bước 3: pipeline không bật")

        openZone(camera, 4)
        assertLocked(zone.state(ActiveZonePage.SAVE), ActiveZonePage.SAVE, 4)
        assertNoWrite(4, ActiveZonePage.SAVE) { zone.force(ActiveZonePage.SAVE) }
        assertEquals(zoneBefore, savedZone(camera, 4), "Bước 4: vùng không đổi")
        closeZone(4)

        openColours(camera, 5)
        val colour = colours.colours().first().name
        listOf(UniformColoursPage.ADD_COLOUR, UniformColoursPage.SAVE).forEach { name ->
            assertLocked(colours.state(name), name, 5)
            assertNoWrite(5, name) { colours.press(name) }
        }
        assertLocked(colours.colourTrash(colour), "thùng rác của màu", 5)
        assertNoWrite(5, "thùng rác của màu") { colours.trashColour(colour) }
        val rows = colours.sets()
        assertLocked(colours.setTrash(0), "thùng rác của bộ", 5)
        assertNoWrite(5, "thùng rác của bộ") { colours.trashSet(0) }
        assertEquals(rows, colours.sets(), "Bước 5: bảng bộ đồng phục không đổi")
        closeColours(5)
        assertEquals(libraryBefore, library(5), "Bước 5: thư viện màu không đổi")

        devCall(START_REQUEST, 6, mapOf("cameraId" to camera.code))?.let { call ->
            issueStart { assertForbidden(call, 6, "API bật pipeline") }
            assertEquals(PipelineState.STOPPED, pipeline(camera.code, 6), "Bước 6: pipeline vẫn tắt")
        }
        devCall(SAVE_RULES, 7, mapOf("cameraId" to camera.code, "rules" to renamedSets(camera, 7)))?.let { call ->
            assertForbidden(call, 7, "API lưu bộ đồng phục")
            assertEquals(setsBefore, savedSets(camera, 7), "Bước 7: bộ đồng phục không đổi")
        }
        assertOk(api(Role.OPERATOR) { summary() }, 8, "API summary với Operator")
        finishWithBlockers()
    }

    private fun assertLocked(state: ControlState?, what: String, step: Int) =
        assertTrue(state != null && !state.enabled && state.dimmed, "Bước $step: $what hiện nhưng mờ")

    private fun assertNoWrite(step: Int, what: String, press: () -> Unit) =
        assertEquals(emptyList<String>(), writesDuring(press), "Bước $step: bấm $what không gửi request ghi")
}
