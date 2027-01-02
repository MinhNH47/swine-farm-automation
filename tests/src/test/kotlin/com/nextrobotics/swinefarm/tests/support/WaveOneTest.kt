package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import org.junit.jupiter.api.Assertions.assertTrue

/** Các ca đợt 1 chỉ mở phiên trên origin QA đã khai báo. */
abstract class WaveOneTest : BlockerTest() {
    override val captureSessionArtifacts = false
    override val apiOrigin: String get() = qaOrigin("SF_WAVE1_QA_ORIGIN")

    override fun checkPreconditions() {
        qaOrigin("SF_WAVE1_QA_ORIGIN")
    }

    protected fun requireQaAccounts(vararg roles: Role) {
        for (role in roles) {
            if (!EnvConfig.hasCredentials(role)) blocked(1, "thiếu tài khoản QA của ${role.name}")
        }
    }

    protected fun signInQa(role: Role, step: Int, isolated: Boolean = false): LoginPage {
        val login = if (isolated) LoginPage(openIsolatedTab("en-US")) else loginPage
        val menu = login.onSameTab(::NavBarPage)
        login.setViewport(1440, 900)
        login.open()
        if (login.languageStorage() != "en") login.switchLanguage(EN)
        assertTrue(login.loginAndWait(credentialsOf(role)), "Bước $step: đăng nhập qua trang Sign In")
        assertTrue(login.waitUntil {
            login.hasNonBlankStoredToken() && menu.isSidebarShown() &&
                menu.accountCard().role == PermissionGroupsPage.GROUPS_EN[role.ordinal]
        }, "Bước $step: có phiên xác thực đúng nhóm QA")
        return login
    }

    protected fun requireFixturePhoto(file: String, step: Int): java.nio.file.Path {
        val photo = runCatching { java.nio.file.Path.of(file).toRealPath() }.getOrNull()
        val extension = photo?.fileName?.toString()?.substringAfterLast('.')?.lowercase()
        if (photo == null || !java.nio.file.Files.isRegularFile(photo) || extension !in setOf("png", "jpg", "jpeg")) {
            blocked(step, "chưa có ảnh tình nguyện viên QA được cấp cho form FaceID")
        }
        return photo
    }

    protected fun requireIsolatedDeployment(step: Int) {
        if (!EnvConfig.boolean("SF_WAVE1_DISPOSABLE", false)) {
            blocked(step, "cần triển khai QA dùng một lần với SF_WAVE1_DISPOSABLE=true")
        }
    }
}
