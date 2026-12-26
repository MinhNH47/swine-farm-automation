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

    fun launchOptions(profile: DeviceProfile, target: BrowserTarget? = null): BrowserType.LaunchOptions {
        val options = BrowserType.LaunchOptions()
            .setHeadless(EnvConfig.headless)
            .setSlowMo(EnvConfig.slowMoMs)
        if ((target?.engine ?: profile.engine) == DeviceProfile.Engine.CHROMIUM) {
            options.setArgs(if (target == null) CHROMIUM_ARGS else CHROMIUM_ARGS + "--start-maximized")
            if (target == null) EnvConfig.browserChannel?.let { options.setChannel(it) }
            target?.channel?.let { options.setChannel(it) }
            target?.executable?.let { options.setExecutablePath(it) }
        }
        return options
    }

    fun contextOptions(profile: DeviceProfile, captureVisualArtifacts: Boolean = true): Browser.NewContextOptions {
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
        if (captureVisualArtifacts && EnvConfig.recordVideo) {
            options.setRecordVideoDir(Paths.get(EnvConfig.videoDir)).setRecordVideoSize(w, h)
        }
        return options
    }

    /** Dùng cấu hình chung của browser/context cho Chromium mở lại với cùng hồ sơ. */
    fun persistentContextOptions(profile: DeviceProfile): BrowserType.LaunchPersistentContextOptions {
        val launch = launchOptions(profile)
        val context = contextOptions(profile, captureVisualArtifacts = false)
        return BrowserType.LaunchPersistentContextOptions().apply {
            args = launch.args
            channel = launch.channel
            headless = launch.headless
            slowMo = launch.slowMo
            viewportSize = context.viewportSize
            ignoreHTTPSErrors = context.ignoreHTTPSErrors
            locale = context.locale
            timezoneId = context.timezoneId
            deviceScaleFactor = context.deviceScaleFactor
            isMobile = context.isMobile
            hasTouch = context.hasTouch
            userAgent = context.userAgent
        }
    }

    fun applyDefaultTimeout(page: Page) {
        page.setDefaultTimeout(EnvConfig.defaultTimeoutMs.toDouble())
        page.setDefaultNavigationTimeout(EnvConfig.defaultTimeoutMs.toDouble())
    }

    fun startTracing(context: BrowserContext, captureVisualArtifacts: Boolean) {
        if (!EnvConfig.trace) return
        context.tracing().start(Tracing.StartOptions().setScreenshots(captureVisualArtifacts).setSnapshots(true).setSources(false))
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
                val safeToKeep = runCatching {
                    context.tracing().stop(Tracing.StopOptions().setPath(path))
                    TraceRedactor.redact(path, EnvConfig.secrets().values)
                }.getOrDefault(false)
                if (safeToKeep) {
                    log.info("Trace: {}", path.toAbsolutePath())
                } else {
                    Files.deleteIfExists(path)
                    log.warn("Đã xóa trace {}: không che được hết mật khẩu", path.fileName)
                }
            } else {
                context.tracing().stop()
            }
        }.onFailure { log.warn("Không dừng được trace: {}", it.javaClass.simpleName) }
    }
}
