package com.nextrobotics.swinefarm.tests.security

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.FaceApiClient
import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.FaceSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Chỉ đọc: chuỗi thử của Testcases được gửi vào ô tìm và tham số GET, không gửi vào request ghi. */
class InjectionTest : SecurityTestSupport() {
    private val face = FaceAccessPage()
    private val registration = FaceRegistrationPage()
    private val profiles = FaceProfilesPage()

    @Test
    @Tag("TCSEC_005") @Tag("SecurityPermissionCase")
    @DisplayName("TCSEC_005 Chuỗi kiểu SQL trong ô tìm và tham số API không làm lộ thêm dữ liệu, không gây lỗi máy chủ")
    fun TCSEC_005() {
        val origin = qaOrigin()
        independently(
            { searchProfiles() },
            { searchUsers() },
            {
                val result = CameraApiClient(tokenOf(), origin).use { it.inZone(PAYLOAD, "vehicle") }
                val rows = assertHandled(3, "GET /api/cameras", result)
                assertEquals(0, rows.size, "Bước 3: số camera trả về cho khu vực không tồn tại")
            },
            {
                PigCountingApiClient(tokenOf(), origin).use { api ->
                    assertNotWider(4, "GET /api/pig-counting/sessions", { api.sessions(0) }, { api.sessionsWithLimit("200$PAYLOAD") })
                }
            },
            {
                FaceApiClient(tokenOf(), origin).use { api ->
                    assertNotWider(5, "GET /api/faceid/profiles", { api.profiles(0) }, { api.profilesAt("0$PAYLOAD") })
                }
            },
        )
    }

    // ── Ô tìm ─────────────────────────────────────────────────────────────────

    private fun searchProfiles() {
        loginAs()
        face.setViewport(1440, 900)
        navBar.clickMenu(NavBarPage.FACEID_MENU_EN)
        assertTrue(face.waitForPath(FaceAccessPage.PATH, OPEN_LIMIT), "Bước 1: mở ${NavBarPage.FACEID_MENU_EN}")
        face.openTab(FaceAccessPage.Tab.REGISTRATION)
        assertTrue(registration.waitForForm(OPEN_LIMIT), "Bước 1: tab FaceID Registration mở")
        registration.openSubTab(FaceRegistrationPage.SubTab.PROFILES)
        // Bảng rỗng từ đầu thì ô tìm trả rỗng không chứng minh được gì.
        if (!profiles.waitForRows(OPEN_LIMIT)) blocked(1, "Registered Profiles cần ít nhất 1 hồ sơ")
        searchFor(1, face, "/api/faceid/", { profiles.count() to profiles.rows() }, { profiles.search(PAYLOAD) })
        assertOnlyMatches(1, profiles.rows().map { it.cells })
    }

    private fun searchUsers() {
        openUsers(step = 2)
        searchFor(2, users, "/api/users", { users.shownText() to users.rows() }, { users.search(PAYLOAD) })
        assertEquals(PAYLOAD, users.searchValue(), "Bước 2: ô tìm giữ chuỗi đã nhập")
        val rows = users.rows()
        assertOnlyMatches(2, rows.map { listOf(it.name, it.email) })
        assertEquals(rows.size, users.shownCount(), "Bước 2: số người dùng đang hiển thị bằng số dòng của bảng")
    }

    /** Tìm rồi chờ bảng cập nhật; không request nào được trả lỗi máy chủ. */
    private fun searchFor(step: Int, view: BasePage, apiPrefix: String, snapshot: () -> Any?, search: () -> Unit) {
        settle(view, apiPrefix, snapshot, search)
        val failed = apiCalls().filter { it.status >= 500 }.map { "${it.method} ${it.path}" }
        assertEquals(emptyList<String>(), failed, "Bước $step: request trả lỗi máy chủ sau khi tìm")
    }

    private fun assertOnlyMatches(step: Int, rows: List<List<String>>) =
        assertEquals(0, rows.count { cells -> cells.none { PAYLOAD in it } }, "Bước $step: số dòng không chứa chuỗi đã tìm")

    // ── API ───────────────────────────────────────────────────────────────────

    /** 200 phải có danh sách nhận diện được, 400 là từ chối; mã khác không đạt. */
    private fun assertHandled(step: Int, what: String, result: ApiResult): List<JsonObject> {
        assertTrue(result.status == 200 || result.status == 400, "Bước $step: $what trả ${result.status}, cần 200 hoặc 400")
        if (result.status == 400) return emptyList()
        val rows = FaceSpec.rows(result)
        assertNotNull(rows, "Bước $step: $what trả 200 nhưng không có danh sách")
        return rows
    }

    /** Lượt sạch chạy ngay trước lượt thử để dữ liệu mới phát sinh không làm lệch phép so. */
    private fun assertNotWider(step: Int, what: String, clean: () -> ApiResult, probe: () -> ApiResult) {
        val before = clean()
        assertEquals(200, before.status, "Bước $step: $what khi gọi sạch")
        val expected = FaceSpec.rows(before)
        assertNotNull(expected, "Bước $step: $what gọi sạch không có danh sách")
        val actual = assertHandled(step, what, probe())
        assertAll(
            { assertTrue(actual.size <= expected.size, "Bước $step: $what trả ${actual.size} bản ghi, gọi sạch ${expected.size}") },
            { assertEquals(0, RecordSets.countOutside(expected, actual), "Bước $step: số bản ghi ngoài kết quả gọi sạch") },
        )
    }

    private companion object {
        const val PAYLOAD = "' OR '1'='1"
    }
}
