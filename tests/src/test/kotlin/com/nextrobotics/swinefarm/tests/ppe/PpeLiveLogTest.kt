package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.spec.PpeSpec.Item
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Status
import com.nextrobotics.swinefarm.pages.ppe.PpeLogPage
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class PpeLiveLogTest : PpeLiveSupport() {

    @Test
    @Tag("TCPPE_021") @Tag("HappyCase")
    @DisplayName("TCPPE_021 Access Log, ô tổng và box ở tab thứ hai tự cập nhật trong 5 giây khi có lượt thiếu ủng")
    fun TCPPE_021() {
        val camera = sampledCamera()
        open()
        val tab = openNewTab()
        switchToTab(0)
        val second = PpePage(tab)
        val log = PpeLogPage(tab)
        second.navigate(PpePage.PATH)
        assertTrue(second.waitForTitle(PpePage.TITLE, OPEN_LIMIT), "Bước 1: trang mở ở tab thứ hai")
        val before = numbers(1, second)
        openLog(1, second, log)
        val badge = log.badge()
        assertNotNull(badge, "Bước 1: ô tổng")
        val document = second.documentIdentity()

        select(camera, 2)
        start(camera, 2)
        val expected = listOf(before[0] + 1, before[1] + 1, before[2])
        val fresh = pass(camera, 3, "no-boots", NO_BOOTS) { added ->
            val row = log.firstRow()
            row != null && isRowOf(row, added.first()) && row.text(PpeLogPage.STATUS) == NON_COMPLIANT &&
                row.text(PpeLogPage.MISSING) == "Boots" && log.badge() == badge + 1 && second.numbers() == expected
        }
        assertScored(fresh, 3, Status.NON_COMPLIANT, listOf(Item.BOOTS))
        assertAll(
            { assertEquals(badge + 1, log.badge(), "Bước 4: ô tổng tăng 1") },
            { assertEquals(expected, second.numbers(), "Bước 4: Total Checks Today, Violations Today tăng 1") },
            { assertEquals(document, second.documentIdentity(), "Bước 3: tab thứ hai không tải lại") },
        )
        stop(camera, 5)
        finishWithBlockers()
    }
}
