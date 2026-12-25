package com.nextrobotics.swinefarm.tests.lang

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.EventBellPage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock

@Tag("TCLANG")
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("swine-farm-system-admin-bell")
abstract class LanguageTest : AppTest() {
    override val captureSessionArtifacts = false

    protected val layout = LayoutPage()
    protected val events = EventsPage()
    protected val bell = EventBellPage()
    protected val dashboard = DashboardPage()

    protected fun dashboardIn(step: Int, vi: Boolean, on: LayoutPage = layout) {
        val subtitle = if (vi) DASH_VI else DASH_EN
        assertTrue(on.waitUntil(TIMEOUT) {
            on.currentPath() == DashboardPage.PATH &&
                on.isHeadingVisible(NavBarPage.PRODUCT_NAME) && on.contentHasText(subtitle)
        }, "Bước $step: Dashboard đúng đường dẫn, tiêu đề và phụ đề $subtitle")
    }

    protected fun eventsIn(step: Int, vi: Boolean, on: LayoutPage = layout) {
        val title = if (vi) EVENTS_VI else EVENTS_EN
        assertTrue(on.waitUntil(TIMEOUT) { on.currentPath() == EventsPage.PATH && on.isHeadingVisible(title) },
            "Bước $step: trang /events có tiêu đề $title")
    }

    protected fun sidebarIn(step: Int, vi: Boolean, on: NavBarPage = navBar) {
        val labels = if (vi) NavBarPage.MENU_VI else NavBarPage.MENU_EN
        assertTrue(on.waitUntil(TIMEOUT) {
            on.menuNames().firstOrNull() == labels.first() &&
                on.groupLabel().renderedText == if (vi) NavBarPage.GROUP_VI else NavBarPage.GROUP_EN
        }, "Bước $step: tên đầu sidebar và nhãn nhóm đúng ngôn ngữ")
        selected(step, vi, on)
    }

    protected fun selected(step: Int, vi: Boolean, on: NavBarPage = navBar) {
        val active = if (vi) VI else EN
        assertTrue(on.waitUntil(TIMEOUT) {
            on.isLanguageButtonVisible(active) && on.languageButtonBackground(active).isBlue
        }, "Bước $step: nút $active có nền xanh")
    }

    protected fun switchColors(step: Int, vi: Boolean, on: NavBarPage = navBar) {
        selected(step, vi, on)
        val active = if (vi) VI else EN
        val inactive = if (vi) EN else VI
        assertColor(NavBarPage.ACTIVE_TEXT, on.languageButtonTextColor(active), "Bước $step: chữ nút $active màu trắng")
        assertTrue(on.waitUntil(TIMEOUT) {
            !on.languageButtonBackground(inactive).isBlue && on.languageButtonTextColor(inactive).isGray &&
                on.languageButtonEffectiveBackground(inactive).isDark
        }, "Bước $step: nút $inactive chữ xám nền tối")
    }

    protected fun loginIn(step: Int, vi: Boolean, on: LoginPage = loginPage) {
        val labels = if (vi) LOGIN_VI else LOGIN_EN
        val code = if (vi) VI else EN
        assertTrue(on.waitForPath(LoginPage.PATH, TIMEOUT) && on.waitForForm(TIMEOUT),
            "Bước $step: trang đăng nhập hiển thị")
        assertEquals(labels.take(2), on.fields().map { it.label }, "Bước $step: nhãn đăng nhập đúng ngôn ngữ")
        assertEquals(labels.last(), on.submitText(), "Bước $step: nút đăng nhập đúng ngôn ngữ")
        assertTrue(on.waitUntil(TIMEOUT) { on.selectedLanguage() == code }, "Bước $step: nút $code được chọn")
        assertEquals(listOf(if (vi) VI_FLAG else EN_FLAG, code), on.languageText(code).split(WHITESPACE),
            "Bước $step: công tắc có cờ và mã đúng ngôn ngữ")
    }

    protected fun openBell(step: Int, vi: Boolean, on: EventBellPage = bell) {
        assertTrue(on.open(), "Bước $step: hộp chuông mở")
        assertTrue(on.hasLocalizedControls(if (vi) BELL_VI else BELL_EN, if (vi) VIEW_VI else VIEW_EN),
            "Bước $step: tiêu đề và nút cuối hộp chuông đúng ngôn ngữ")
    }

    protected fun switchToEnglish(step: Int) {
        navBar.switchLanguage(EN)
        sidebarIn(step, vi = false)
        assertColor(NavBarPage.ACTIVE_TEXT, navBar.languageButtonTextColor(EN), "Bước $step: nút EN chữ trắng")
    }

    protected fun browserToken(step: Int): String {
        val token = loginPage.localStorageItem(TOKEN)?.takeIf(String::isNotBlank)
        assertNotNull(token, "Bước $step: phiên có khóa xác thực")
        return token
    }

    protected fun seed(step: Int, prefix: String, severity: String = TestDataFactory.DEFAULT_SEVERITY): EventPayload {
        val camera = config(step, "SF_CAMERA_ID", "camera của fixture MQTT")
        config(step, "SF_MQTT_HOST", "broker MQTT của fixture")
        config(step, "SF_FARM_ID", "farm của fixture MQTT")
        return TestDataFactory.eventPayload("$prefix $runId", severity = severity, cameraId = camera)
    }

    protected fun publish(step: Int, fixture: EventPayload, setup: Boolean = false) {
        val accepted = publishEvent(fixture)
        if (setup && !accepted) blocked(step, "broker chưa xác nhận event Seed của pre-condition")
        assertTrue(accepted, "Bước $step: MQTT broker xác nhận payload fixture")
    }

    protected fun awaitFixture(step: Int, fixture: EventPayload) {
        assertTrue(events.waitUntil(FIXTURE_TIMEOUT) { events.hasDetection(fixture.detectedObject) },
            "Bước $step: bảng có dòng event của lượt chạy")
    }

    protected fun config(step: Int, key: String, description: String): String =
        EnvConfig.optional(key)?.takeIf(String::isNotBlank) ?: blocked(step, "thiếu $description ($key)")

    protected fun blocked(step: Int, reason: String): Nothing = abort("Blocked bước $step. $reason")

    protected fun consoleIssueCount(): Int = consoleErrors().size + pageErrors().size

    companion object {
        protected const val TIMEOUT = 10_000L
        protected const val FIXTURE_TIMEOUT = 15_000L
        protected const val LANG = "cpf_lang"
        protected const val TOKEN = "cpf_token"
        protected const val EN = "EN"
        protected const val VI = "VI"
        protected const val DASH_EN = "Farm Monitoring Overview"
        protected const val DASH_VI = "Toàn cảnh giám sát trại"
        protected const val EVENTS_EN = "AI Event Inbox"
        protected const val EVENTS_VI = "Hộp thư sự kiện AI"
        protected const val USERS = "/users"
        protected const val ALL_SEVERITY_EN = "All Severity"
        protected const val ALL_SEVERITY_VI = "Tất cả mức độ"
        protected const val ALL_STATUS_EN = "All Status"
        protected const val ALL_STATUS_VI = "Tất cả trạng thái"
        protected const val COPYRIGHT = "© 2026 CP Swine Farm System"
        protected const val FOOTER_EN = "Enterprise Biosecurity Monitoring System"
        protected const val FOOTER_VI = "Hệ thống giám sát an toàn sinh học doanh nghiệp"
        val DASH_METRICS_EN = listOf("Active Cameras", "Offline Cameras", "Total Critical Events", "Pig In / Out")
        val DASH_METRICS_VI = listOf("Camera hoạt động", "Camera ngoại tuyến", "Tổng sự kiện nghiêm trọng", "Heo nhập / xuất")
        private const val BELL_EN = "Event Violations"
        private const val BELL_VI = "Sự kiện vi phạm"
        private const val VIEW_EN = "View All Events"
        private const val VIEW_VI = "Xem tất cả sự kiện"
        private const val EN_FLAG = "🇬🇧"
        private const val VI_FLAG = "🇻🇳"
        private val LOGIN_EN = listOf("Username", "Password", "Sign In")
        private val LOGIN_VI = listOf("Tên đăng nhập", "Mật khẩu", "Đăng nhập")
        private val WHITESPACE = Regex("""\s+""")
    }
}
