package com.nextrobotics.swinefarm.core.config

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Page
import com.microsoft.playwright.Tracing
import com.nextrobotics.swinefarm.core.utils.TraceRedactor
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Paths

object BrowserConfig {

    private val log = LoggerFactory.getLogger(BrowserConfig::class.java)

    private val CHROMIUM_ARGS = listOf("--disable-extensions", "--disable-infobars", "--disable-dev-shm-usage")

    fun launchOptions(profile: DeviceProfile): BrowserType.LaunchOptions {
        val options = BrowserType.LaunchOptions()
            .setHeadless(EnvConfig.headless)
            .setSlowMo(EnvConfig.slowMoMs)
        if (profile.engine == DeviceProfile.Engine.CHROMIUM) {
            options.setArgs(CHROMIUM_ARGS)
            EnvConfig.browserChannel?.let { options.setChannel(it) }
        }
        return options
    }

    fun persistentOptions(profile: DeviceProfile): BrowserType.LaunchPersistentContextOptions {
        val (width, height) = profile.viewport
        return BrowserType.LaunchPersistentContextOptions()
            .setHeadless(EnvConfig.headless)
            .setSlowMo(EnvConfig.slowMoMs)
            .setArgs(CHROMIUM_ARGS)
            .setViewportSize(width, height)
            .setIgnoreHTTPSErrors(EnvConfig.ignoreHttpsErrors)
            .setLocale(EnvConfig.locale)
            .setTimezoneId(EnvConfig.timezone)
            .also { options -> EnvConfig.browserChannel?.let { options.setChannel(it) } }
    }

    fun contextOptions(profile: DeviceProfile, captureSessionArtifacts: Boolean = true): Browser.NewContextOptions {
        val (w, h) = profile.viewport
        val options = Browser.NewContextOptions()
            .setViewportSize(w, h)
            .setIgnoreHTTPSErrors(EnvConfig.ignoreHttpsErrors)
            .setLocale(EnvConfig.locale)
            .setTimezoneId(EnvConfig.timezone)
        if (profile.isMobile) options.setIsMobile(true)
        if (profile.hasTouch) options.setHasTouch(true)
        profile.deviceScaleFactor?.let { options.setDeviceScaleFactor(it) }
        profile.userAgent?.let { options.setUserAgent(it) }
        if (captureSessionArtifacts && EnvConfig.recordVideo) {
            options.setRecordVideoDir(Paths.get(EnvConfig.videoDir)).setRecordVideoSize(w, h)
        }
        return options
    }

    fun applyDefaultTimeout(page: Page) {
        page.setDefaultTimeout(EnvConfig.defaultTimeoutMs.toDouble())
        page.setDefaultNavigationTimeout(EnvConfig.defaultTimeoutMs.toDouble())
    }

    fun startTracing(context: BrowserContext) {
        if (!EnvConfig.trace) return
        context.tracing().start(Tracing.StartOptions().setScreenshots(true).setSnapshots(true).setSources(false))
    }

    /**
     * Dừng trace; chỉ lưu `reports/traces/<name>.zip` khi test lỗi. Mật khẩu (`*_PASS`) trong trace được che;
     * che không hết thì xóa file để không lưu mật khẩu ra đĩa.
     */
    fun stopTracing(context: BrowserContext, name: String, save: Boolean) {
        if (!EnvConfig.trace) return
        runCatching {
            if (save) {
                val path = EnvConfig.reportPath(EnvConfig.traceDir, "$name.zip")
                context.tracing().stop(Tracing.StopOptions().setPath(path))
                if (TraceRedactor.redact(path, EnvConfig.secrets().values)) {
                    log.info("Trace: {}", path.toAbsolutePath())
                } else {
                    Files.deleteIfExists(path)
                    log.warn("Đã xóa trace {}: không che được hết mật khẩu", path.fileName)
                }
            } else {
                context.tracing().stop()
            }
        }.onFailure { log.warn("Không dừng được trace: {}", it.message) }
    }
}
