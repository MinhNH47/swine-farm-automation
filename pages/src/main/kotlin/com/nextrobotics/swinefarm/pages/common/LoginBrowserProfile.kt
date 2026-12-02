package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Playwright
import com.nextrobotics.swinefarm.core.config.BrowserConfig
import com.nextrobotics.swinefarm.core.config.DeviceProfile
import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.nio.file.Files
import java.nio.file.Path

/** Giữ cùng thư mục hồ sơ khi đóng và mở lại Chromium trong TCLOG_017. */
class LoginBrowserProfile : AutoCloseable {
    private val directory = Files.createTempDirectory(Files.createDirectories(Path.of("build")), "login-profile-")

    fun <T> open(action: (LoginPage) -> T): T {
        return Playwright.create().use { playwright ->
            val (width, height) = DeviceProfile.DESKTOP.viewport
            val options = BrowserType.LaunchPersistentContextOptions()
                .setHeadless(EnvConfig.headless)
                .setSlowMo(EnvConfig.slowMoMs)
                .setIgnoreHTTPSErrors(EnvConfig.ignoreHttpsErrors)
                .setViewportSize(width, height)
                .setLocale(EnvConfig.locale)
                .setTimezoneId(EnvConfig.timezone)
            EnvConfig.browserChannel?.let { options.setChannel(it) }
            playwright.chromium().launchPersistentContext(directory, options).use { context ->
                context.onPage(BrowserConfig::applyDefaultTimeout)
                val page = context.pages().firstOrNull() ?: context.newPage()
                BrowserConfig.applyDefaultTimeout(page)
                action(LoginPage(page))
            }
        }
    }

    override fun close() {
        val root = Path.of("build").toAbsolutePath().normalize()
        val profile = directory.toAbsolutePath().normalize()
        check(profile.parent == root)
        Files.walk(profile).use { files ->
            files.sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) }
        }
    }
}
