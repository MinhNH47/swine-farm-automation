package com.nextrobotics.swinefarm.tests.security

import com.nextrobotics.swinefarm.api.client.AuthApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TraceRedactor
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class PasswordExposureTest : SecurityTestSupport() {

    @Test
    @Tag("TCSEC_003") @Tag("SecurityPermissionCase")
    @DisplayName("TCSEC_003 Mật khẩu được che khi nhập, không nằm trong Local Storage, URL, phản hồi đăng nhập và danh sách người dùng")
    fun TCSEC_003() {
        val origin = qaOrigin()
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        // Dạng nguyên văn, escape JSON và mã hóa URL.
        val secret = TraceRedactor.formsOf(listOf(admin.password))
        assertNotNull(secret, "Bước 1: mật khẩu cấu hình rỗng")
        val traffic = loginPage.inspectLoginTraffic(admin.password) {
            loginPage.open()
            assertTrue(loginPage.waitForForm(), "Bước 1: form đăng nhập có ô type password")
            loginPage.fillUsername(admin.username)
            loginPage.fillPassword(admin.password)
            val field = loginPage.fields().last()
            assertTrue(field.label.startsWith("Password") && field.type == "password", "Bước 1: ô Password có type là password")
            assertTrue(loginPage.passwordMatches(admin.password), "Bước 1: ô che giữ đúng giá trị vừa nhập")
            loginPage.submitByClick()
            assertTrue(navBar.waitForSidebar(), "Bước 2: đăng nhập thành công")
        }
        assertTrue(loginPage.hasNonBlankStoredToken(), "Bước 2: Local Storage có cpf_token")
        assertEquals(0, loginPage.localStorageKeys(secret).size, "Bước 2: số khóa Local Storage chứa mật khẩu")
        val keys = loginPage.localStorageKeys()
        assertTrue("cpf_lang" in keys, "Bước 2: Local Storage có cpf_lang")
        // Q65 chưa chốt: khóa khác được phép khi không chứa mật khẩu, chỉ ghi lại tên.
        log.info("Bước 2: khóa Local Storage ngoài cpf_token, cpf_lang: {}", keys - setOf("cpf_token", "cpf_lang"))
        assertAll(
            {
                val response = AuthApiClient(origin).use { it.login(admin) }
                assertEquals(200, response.status, "Bước 3: POST /api/auth/login")
                assertTrue(LoginResponseSpec.hasTokenField(response), "Bước 3: phản hồi đăng nhập có token")
                assertFalse(secret.containsMatchIn(response.body) || LoginResponseSpec.hasPasswordOrHash(response),
                    "Bước 3: phản hồi đăng nhập chứa mật khẩu hoặc mã băm")
            },
            {
                val response = UserApiClient(browserToken(loginPage), origin).use { it.list() }
                assertEquals(200, response.status, "Bước 4: GET /api/users")
                assertNotNull(UserListSpec.directory(response)?.find(admin.username), "Bước 4: danh sách phải có tài khoản System Admin")
                assertFalse(secret.containsMatchIn(response.body) || LoginResponseSpec.exposesPassword(response),
                    "Bước 4: danh sách người dùng chứa trường mật khẩu hoặc mã băm")
            },
            {
                assertEquals(1, traffic.loginPosts, "Bước 5: số request đăng nhập")
                assertFalse(traffic.incomplete, "Bước 5: chưa quan sát đủ request")
                assertTrue(traffic.loginBodyHasPassword, "Bước 5: mật khẩu nằm trong body của request đăng nhập")
                assertFalse(traffic.requestLeak, "Bước 5: mật khẩu nằm trong URL, header hoặc request khác")
            },
        )
    }
}
