package com.nextrobotics.swinefarm.tests.events

import com.nextrobotics.swinefarm.tests.support.below
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class EventsMobileTest : EventsTestSupport() {

    @Test
    @Tag("TCEVT_032")
    @Tag("HappyCase")
    @Tag("Android")
    @DisplayName("TCEVT_032 Xác minh trang AI Events và trang chi tiết trên Android (Chrome) màn dọc và ngang: trang co giãn, box xếp lại, bảng cuộn trong khung, trang không cuộn ngang; đổi Status được.")
    fun TCEVT_032() {
        mobileEvents("dien thoai Android")
    }

    @Test
    @Tag("TCEVT_033")
    @Tag("HappyCase")
    @Tag("iOS")
    @DisplayName("TCEVT_033 Xác minh trang AI Events và trang chi tiết trên iOS (Safari) màn dọc và ngang: trang co giãn, box xếp lại, bảng cuộn trong khung, trang không cuộn ngang; đổi Status được.")
    fun TCEVT_033() {
        mobileEvents("dien thoai iOS")
    }

    private fun mobileEvents(description: String) {
        val seed = publish(1, description, camera(1))
        openList(2, mobile = true)
        assertTrue(layout.waitForMobileMenu() && !navBar.mobileSidebarVisible(), "Bước 2: sidebar ẩn và có nút menu")
        expectRows(3, seed)
        val boxes = events.metricBoxes()
        assertEquals(4, boxes.size, "Bước 3: đủ bốn box")
        assertTrue(boxes.all { it != null } && boxes.zipWithNext().any { (a, b) -> below(b, a) } &&
            events.summaryLabelsFit(), "Bước 3: các box xuống hàng và chữ vừa khung")
        assertFalse(events.hasHorizontalScroll(), "Bước 3: trang dọc không cuộn ngang")
        assertTrue(events.scrollTableToActions(), "Bước 4: cuộn ngang bên trong khung tới Actions")
        val id = requiredValue(events.rowId(seed.marker), "Bước 4: mã fixture trước thao tác")
        events.tapResolved(seed.marker)
        assertTrue(events.waitForStatus(seed.marker, RESOLVED), "Bước 4: tick đổi sang Resolved")
        events.tapEventCode(seed.marker)
        assertTrue(detail.waitForDetail(10_000) == id && detail.waitForContent(10_000), "Bước 5: mở đúng chi tiết")
        val layout = detail.layout()
        assertTrue(below(layout.information, layout.video) && below(layout.actions, layout.information) &&
            below(layout.timeline, layout.actions) && detail.contentFitsViewport(), "Bước 5: các khối xếp dọc và video vừa khung")
        assertFalse(detail.hasHorizontalScroll(), "Bước 6: chi tiết dọc không cuộn ngang")
        detail.setViewport(844, 390)
        assertTrue(detail.waitUntil { detail.contentFitsViewport() && detail.textDoesNotOverlap() },
            "Bước 7: các khối vừa khung, chữ không chồng nhau khi xoay ngang")
        assertFalse(detail.hasHorizontalScroll(), "Bước 8: chi tiết ngang không cuộn ngang")
        assertTrue(detail.statusIs(RESOLVED), "Bước 8: trạng thái vẫn Resolved")
    }
}
