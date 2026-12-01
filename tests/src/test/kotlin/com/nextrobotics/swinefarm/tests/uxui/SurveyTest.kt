package com.nextrobotics.swinefarm.tests.uxui

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.SurveyPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import com.nextrobotics.swinefarm.tests.support.RunReport
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/**
 * Khảo sát cấu trúc trang (aria snapshot) để chọn locator cho module TCUXUI.
 * Gắn tag `manual`: chỉ chạy khi gọi rõ `-PincludeTags=manual`.
 * Lưu ý: bấm chuông có thể đánh dấu đã đọc các event của tài khoản System Admin.
 */
@Tag("manual")
class SurveyTest : AppTest() {

    private val survey get() = SurveyPage()
    private val out = StringBuilder()

    @Test
    @DisplayName("Khảo sát aria snapshot: trang đăng nhập, sidebar, header, thẻ tài khoản, hộp chuông")
    fun survey() {
        out.appendLine("# Khảo sát cấu trúc trang").appendLine()
        out.appendLine("- Web: ${EnvConfig.baseUrl}")
        out.appendLine("- Mã chạy: $runId; viewport ${EnvConfig.viewport.first}x${EnvConfig.viewport.second}; cpf_lang = en").appendLine()

        loginPage.open()
        section("Trang /login", survey.bodySnapshot(), survey.interactives("body"))

        val loggedIn = loginPage.loginAndWait(credentialsOf(Role.SYSTEM_ADMIN))
        out.appendLine("- Đăng nhập System Admin: ${if (loggedIn) "thành công" else "không rời khỏi /login"}; path sau đăng nhập: ${survey.currentPath()}").appendLine()
        if (!loggedIn) {
            // Không chụp snapshot ở đây: ô nhập còn giữ tài khoản vừa điền
            save()
            assertTrue(false) { "Đăng nhập không thành công; xem snapshot.md" }
        }

        survey.navigate("/")
        val shell = survey.waitForAppShell()
        out.appendLine("- localStorage có khóa: ${survey.localStorageKeys()}")
        out.appendLine("- Thẻ HTML: aside=${survey.visibleCount("aside")}, nav=${survey.visibleCount("nav")}, header=${survey.visibleCount("header")}, main=${survey.visibleCount("main")}").appendLine()

        val sidebar = survey.sidebar()
        out.appendLine("- Sidebar: ${survey.describe(sidebar)}")
        val header = survey.headerBar()
        out.appendLine("- Header (thanh chứa chuông): ${survey.describe(header)}")
        val card = survey.accountCard()
        out.appendLine("- Thẻ tài khoản: ${survey.describe(card)}")
        out.appendLine("- Nút chuông: ${survey.describe(survey.bell())}").appendLine()

        section("Sidebar", survey.snapshotOf(sidebar), survey.interactives(sidebar))
        section("Header", survey.snapshotOf(header), survey.interactives(header))
        section("Thẻ tài khoản", survey.snapshotOf(card), survey.interactives(card))

        val collapsed = survey.toggleSidebar()
        out.appendLine("- Bấm \"Collapse sidebar\": trang đổi = $collapsed; sidebar sau khi thu gọn: ${survey.describe(survey.sidebar())}").appendLine()
        section("Sidebar thu gọn", survey.snapshotOf(survey.sidebar()), survey.interactives(survey.sidebar()))
        survey.toggleSidebar()
        out.appendLine("- Bấm lại để mở rộng: sidebar ${survey.describe(survey.sidebar())}").appendLine()

        val opened = survey.openBell()
        out.appendLine("## Hộp chuông đang mở").appendLine()
        out.appendLine("- Bấm \"Event Violations\": trang đổi = $opened").appendLine()
        section("Toàn trang khi hộp chuông mở (body)", survey.bodySnapshot(), null)
        section("role=dialog", survey.ariaSnapshot("[role=dialog]"), null)

        val file = save()
        println("Snapshot: $file")
        assertTrue(shell) { "Không thấy navigation sau đăng nhập; xem snapshot.md" }
    }

    @Test
    @DisplayName("Khảo sát aria snapshot: trang AI Events và trang chi tiết sự kiện")
    fun surveyEvents() {
        out.appendLine("# Khảo sát trang AI Events").appendLine()
        loginAs(Role.SYSTEM_ADMIN)
        survey.navigate("/events")
        survey.waitForAppShell()
        val content = survey.contentArea()
        out.appendLine("- Vùng nội dung: ${survey.describe(content)}")
        val firstRow = survey.firstTableRow(timeoutMs = 15_000)
        out.appendLine("- Dòng dữ liệu đầu: ${survey.describe(firstRow)}").appendLine()
        section("Dòng dữ liệu đầu của bảng", survey.snapshotOf(firstRow), survey.interactives(firstRow))
        section("Vùng nội dung /events (rút gọn 120 dòng)", survey.snapshotOf(content)?.lines()?.take(120)?.joinToString("\n"), null)

        val opened = survey.clickFirstRowLastButtonOrLink()
        out.appendLine("- Bấm phần tử bấm được đầu tiên có icon ở dòng đầu: $opened; path: ${survey.currentPath()}").appendLine()
        survey.waitForAppShell()
        section("Trang chi tiết (vùng nội dung)", survey.snapshotOf(survey.contentArea())?.lines()?.take(80)?.joinToString("\n"), survey.interactives(survey.contentArea()))
        val file = RunReport.write("snapshot-events.md", out.toString())
        println("Snapshot: $file")
    }

    @Test
    @DisplayName("Chẩn đoán: bản ghi người dùng của tài khoản Farm Manager trong GET /api/users (chỉ in ra console)")
    fun surveyFarmManagerRecord() {
        val fm = credentialsOf(Role.FARM_MANAGER)
        val token = tokenOf(Role.FARM_MANAGER)
        val users = com.nextrobotics.swinefarm.api.client.UserApiClient(token).use { it.list() }
        val items = com.nextrobotics.swinefarm.api.spec.ResponseSpec.items(users.json)
        val record = items.firstOrNull { com.nextrobotics.swinefarm.api.spec.ResponseSpec.hasValue(it, fm.username, ignoreCase = true) }
        println("GET /api/users → ${users.status}; số bản ghi: ${items.size}; có bản ghi của tài khoản FM: ${record != null}")
        record?.entrySet()?.filter { !Regex("pass|token|secret", RegexOption.IGNORE_CASE).containsMatchIn(it.key) }
            ?.forEach { println("  ${it.key} = ${it.value}") }
        println("Có bản ghi họ tên \"Hoàng Thu Hà\": ${com.nextrobotics.swinefarm.api.spec.ResponseSpec.findByValue(items, "Hoàng Thu Hà") != null}")
    }

    private fun section(title: String, snapshot: String?, items: List<SurveyPage.Interactive>?) {
        out.appendLine("## $title").appendLine()
        out.appendLine("```yaml").appendLine(snapshot ?: "(không có phần tử)").appendLine("```").appendLine()
        if (!items.isNullOrEmpty()) {
            out.appendLine("Phần tử bấm được (${items.size}):").appendLine()
            out.appendLine("| # | thẻ | role | aria-label | title | chữ | icon | href | data-testid | chữ của khối cha |")
            out.appendLine("|---|---|---|---|---|---|---|---|---|---|")
            items.forEachIndexed { i, it ->
                out.appendLine("| $i | ${it.tag} | ${it.role ?: ""} | ${it.ariaLabel ?: ""} | ${it.title ?: ""} | ${md(it.text)} | ${if (it.hasIcon) "có" else ""} | ${it.href ?: ""} | ${it.testId ?: ""} | ${md(it.parentText)} |")
            }
            out.appendLine()
        }
    }

    private fun md(s: String) = s.replace("|", "\\|")

    private fun save() = RunReport.write("snapshot.md", out.toString())
}
