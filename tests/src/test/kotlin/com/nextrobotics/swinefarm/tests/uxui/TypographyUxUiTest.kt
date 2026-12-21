package com.nextrobotics.swinefarm.tests.uxui

import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.TextStyle
import com.nextrobotics.swinefarm.pages.common.TypographyPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import kotlin.time.TimeSource

@Tag("TCUXUI")
@Tag("Windows")
class TypographyUxUiTest : AppTest() {
    private val typography = TypographyPage()

    @Test
    @Tag("TCUXUI_036") @Tag("HappyCase")
    @DisplayName("TCUXUI_036 Kiểm font, cỡ chữ ±1 px, độ đậm, màu và dấu tiếng Việt trên Dashboard và AI Events")
    fun TCUXUI_036() {
        val expected = TypographySpec.load()
        fun verify(token: TypographySpec, style: TextStyle) {
            expected.getValue(token).verify(token.step, style)
        }

        loginAs()
        open(1, DASHBOARD, DashboardPage.PATH, DashboardPage.TITLE)
        val title = typography.titleStyle()
        verify(TypographySpec.TITLE, title)
        val fonts = typography.titleFonts()

        val subtitle = typography.subtitleStyle()
        verify(TypographySpec.SUBTITLE, subtitle)
        assertAll("Bước 3",
            { assertEquals(title.family, subtitle.family, "Font phụ đề khác tiêu đề") },
            { assertTrue(subtitle.sizePx < title.sizePx, "Phụ đề phải nhỏ hơn tiêu đề") },
        )

        val menu = navBar.menuTypography(NavBarPage.EVENTS_MENU_EN)
        verify(TypographySpec.MENU, menu)
        val product = navBar.productTypography()
        verify(TypographySpec.PRODUCT, product)
        assertTrue(product.weight > menu.weight, "Bước 5: tên sản phẩm phải đậm hơn mục AI Events")

        val label = typography.cameraLabelStyle()
        verify(TypographySpec.LABEL, label)
        assertTrue(typography.waitUntil { typography.hasCameraCount() }, "Bước 7: chưa thấy số Active Cameras")
        val count = typography.cameraCountStyle()
        verify(TypographySpec.COUNT, count)
        assertTrue(count.sizePx > label.sizePx, "Bước 7: số Active Cameras phải lớn hơn nhãn")

        open(8, NavBarPage.EVENTS_MENU_EN, EventsPage.PATH, EVENTS_EN)
        assertEquals(TypographyPage.EVENT_ID.uppercase(), typography.eventIdText(), "Bước 9: tiêu đề cột in hoa")
        verify(TypographySpec.COLUMN, typography.eventIdStyle())

        try {
            switchAndCheck(10, "VI", NavBarPage.EVENTS_MENU_VI, EVENTS_VI)
            val vi = typography.titleStyle()
            assertAll("Bước 11",
                { assertEquals(title.family, vi.family, "font-family") },
                { assertEquals(title.sizePx, vi.sizePx, "font-size") },
                { assertEquals(title.weight, vi.weight, "font-weight") },
                { assertEquals(title.color.hex, vi.color.hex, "color") },
                { assertEquals(title.color.a, vi.color.a, "Độ đục") },
                { assertEquals(1, fonts.size, "Font thực tế của tiêu đề Dashboard: $fonts") },
                { assertEquals(fonts, typography.titleFonts(), "Chữ có dấu dùng font khác Dashboard") },
            )
        } finally {
            switchAndCheck(12, "EN", NavBarPage.EVENTS_MENU_EN, EVENTS_EN)
        }
    }

    private fun open(step: Int, menu: String, path: String, title: String) {
        val start = TimeSource.Monotonic.markNow()
        navBar.clickMenu(menu, timeoutMs = TIMEOUT)
        val remaining = TIMEOUT - start.elapsedNow().inWholeMilliseconds
        assertTrue(remaining > 0 && typography.waitUntil(remaining) {
            typography.currentPath() == path && typography.titleText() == title
        }) { "Bước $step: $menu chưa mở tại $path với tiêu đề $title trong 10 giây" }
    }

    private fun switchAndCheck(step: Int, code: String, menu: String, title: String) {
        navBar.switchLanguage(code)
        assertAll("Bước $step",
            { assertTrue(navBar.waitUntil { menu in navBar.menuNames() }, "Sidebar chưa hiện $menu") },
            { assertTrue(typography.waitUntil { typography.titleText() == title }, "Tiêu đề phải là $title") },
            { assertColor(NavBarPage.ACTIVE_BG, navBar.languageButtonBackground(code), "Nền nút $code") },
            { assertColor(NavBarPage.ACTIVE_TEXT, navBar.languageButtonTextColor(code), "Chữ nút $code") },
        )
    }

    companion object {
        private const val DASHBOARD = "Dashboard"
        private const val EVENTS_EN = "AI Event Inbox"
        private const val EVENTS_VI = "Hộp thư sự kiện AI"
        private const val TIMEOUT = 10_000L
    }
}
