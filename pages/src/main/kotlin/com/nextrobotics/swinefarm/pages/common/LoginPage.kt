package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.ConsoleMessage
import com.microsoft.playwright.Dialog
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.Request
import com.microsoft.playwright.Response
import com.microsoft.playwright.TimeoutError
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import java.net.URI
import java.net.URLDecoder
import java.util.function.Consumer
import java.util.function.Predicate
import java.util.regex.Pattern
import javax.imageio.ImageIO
import kotlin.math.abs

/** Trang `/login`. */
class LoginPage(tab: Page? = null) : BasePage(tab) {

    fun open(): LoginPage {
        navigate(PATH)
        return this
    }

    /**
     * Điền tài khoản, bấm "Sign In" / "Đăng nhập" rồi chờ rời khỏi `/login`; false khi vẫn ở `/login` sau [timeoutMs].
     * Mật khẩu trong trace được che khi lưu (`TraceRedactor`, PB-015).
     */
    fun loginAndWait(credentials: Credentials, timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean {
        fillUsername(credentials.username)
        fillPassword(credentials.password)
        submitByClick()
        return waitForUrlPath(timeoutMs) { it != PATH }
    }

    /** true khi form đăng nhập (ô mật khẩu) hiện ra trong [timeoutMs]. */
    fun waitForForm(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(passwordInput(), timeoutMs)

    /** true khi form đăng nhập đang hiển thị (không chờ). */
    fun isFormVisible(): Boolean = passwordInput().isVisible

    /** Ghi lại trạng thái storage trước khi script ứng dụng chạy; đọc bằng [initialStorageWasClear]. */
    fun openFresh(): LoginPage {
        page.addInitScript("""(() => {
            if (window.top === window && /^https?:$/.test(location.protocol)) {
                window.__swineFarmInitialLoginStorageClear =
                    localStorage.getItem('cpf_token') === null && localStorage.getItem('cpf_lang') === null;
            }
        })()""")
        return open()
    }

    fun initialStorageWasClear(): Boolean = page.evaluate("() => window.__swineFarmInitialLoginStorageClear") == true

    fun fillUsername(value: String) = usernameInput().fill(value)

    /** Lỗi của Playwright được thay bằng thông báo không kèm giá trị: log thao tác `fill` có thể chứa mật khẩu. */
    fun fillPassword(value: String) = withRedactedPlaywrightError("Không điền được ô mật khẩu") {
        passwordInput().fill(value)
    }

    private inline fun <T> withRedactedPlaywrightError(message: String, action: () -> T): T =
        try {
            action()
        } catch (_: PlaywrightException) {
            throw IllegalStateException(message)
        }

    fun submitByClick() = submitButton().click()

    fun submitByEnter() = passwordInput().press("Enter")

    /** Bắt response `POST /api/auth/login` do [action] gây ra. Không giữ request body. */
    fun loginResponse(action: () -> Unit): ApiResult {
        val response = page.waitForResponse(Predicate<Response> {
            it.request().method() == "POST" && NetworkRecorder.pathOf(it.url()) == LOGIN_API
        }) { action() }
        return ApiResult(response.status(), response.text())
    }

    data class Field(val label: String, val placeholder: String?, val type: String?)
    data class Feedback(val text: String, val color: CssColor.Rgba, val xFromPassword: Double, val yFromPassword: Double)
    data class FieldStyle(val borders: List<CssColor.Rgba>, val background: CssColor.Rgba)
    data class Logo(val yellow: Int, val red: Int, val yellowCorners: Int, val corners: Int)

    fun fields(): List<Field> = credentialInputs().map { input ->
        Field(
            input.evaluate(
                """e => [...(e.labels || [])].map(l => l.innerText.trim()).join(' ') ||
                    (e.getAttribute('aria-labelledby') || '').split(/\s+/)
                        .map(id => document.getElementById(id)?.innerText.trim() || '').join(' ').trim() ||
                    e.getAttribute('aria-label') || ''""",
            ) as String,
            input.getAttribute("placeholder"),
            input.getAttribute("type"),
        )
    }

    fun usernameValue(): String = usernameInput().inputValue()
    fun passwordLength(): Int = (passwordInput().evaluate("e => e.value.length") as Number).toInt()
    fun passwordMatches(value: String): Boolean =
        withRedactedPlaywrightError("Không so sánh được ô mật khẩu") {
            passwordInput().evaluate("(e, v) => e.value === v", value) == true
        }
    fun passwordFocused(): Boolean = passwordInput().evaluate("e => e === document.activeElement") == true
    fun submitText(): String = submitButton().innerText().trim()
    fun cardBox(): BoundingBox? = boxOf(card())
    fun pageText(): String = page.locator("body").innerText()

    /** Đo màu nền thực được render, kể cả khi background-color trong suốt vì nền là gradient. */
    fun pageBackground(): CssColor.Rgba {
        val sample = page.screenshot(Page.ScreenshotOptions().setClip(4.0, 4.0, 1.0, 1.0))
        val pixel = ImageIO.read(sample.inputStream()).getRGB(0, 0)
        return CssColor.Rgba(pixel shr 16 and 255, pixel shr 8 and 255, pixel and 255, pixel ushr 24, "viewport")
    }

    fun headingText(): String = heading().innerText().trim()
    fun subtitleText(): String = heading().locator("xpath=following-sibling::*[1]").innerText().trim()
    fun cardText(): String = loginContainer().innerText()

    /** Mẫu pixel trên logo; ảnh chỉ ở bộ nhớ và chụp trước khi điền thông tin. */
    fun logoColors(): Logo? {
        val image = logo()
        if (!image.isVisible) return null
        val icon = ImageIO.read(image.screenshot().inputStream()) ?: return null
        var yellow = 0
        var red = 0
        var yellowCorners = 0
        var corners = 0
        for (y in 0 until icon.height) {
            for (x in 0 until icon.width) {
                val rgb = icon.getRGB(x, y)
                val r = rgb shr 16 and 255
                val g = rgb shr 8 and 255
                val b = rgb and 255
                val isYellow = r >= 140 && g >= 110 && r - b >= 65 && g - b >= 45
                if (isYellow) yellow++
                if (r >= 110 && r - g >= 55 && r - b >= 55) red++
                val cornerX = x < icon.width / 8 || x >= icon.width - icon.width / 8
                val cornerY = y < icon.height / 8 || y >= icon.height - icon.height / 8
                if (cornerX && cornerY) {
                    corners++
                    if (isYellow) yellowCorners++
                }
            }
        }
        return Logo(yellow, red, yellowCorners, corners)
    }

    fun logoBox(): BoundingBox? = boxOf(logo())

    fun languageText(code: String): String = languageButton(code).innerText().trim()
    fun languageBox(code: String): BoundingBox? = boxOf(languageButton(code))

    /** Dùng trạng thái ARIA nếu có; nếu không có, dùng nút có nền đậm hơn. */
    fun selectedLanguage(): String? {
        val en = languageButton("EN")
        val vi = languageButton("VI")
        val enState = selectedState(en)
        val viState = selectedState(vi)
        if (enState != null || viState != null) {
            return when {
                enState == true && viState != true -> "EN"
                viState == true && enState != true -> "VI"
                else -> null
            }
        }

        val enBg = colorOf(en, "background-color")
        val viBg = colorOf(vi, "background-color")
        return when {
            enBg.a > viBg.a -> "EN"
            viBg.a > enBg.a -> "VI"
            enBg.a == 0 -> null
            else -> {
                val background = effectiveBackground(card())
                fun distance(color: CssColor.Rgba): Int =
                    abs(color.r - background.r) + abs(color.g - background.g) + abs(color.b - background.b)
                when {
                    distance(enBg) > distance(viBg) -> "EN"
                    distance(viBg) > distance(enBg) -> "VI"
                    else -> null
                }
            }
        }
    }

    fun switchLanguage(code: String) {
        languageButton(code).click()
    }

    fun languageStorage(): String? = localStorageItem("cpf_lang")
    fun hasStoredToken(): Boolean = page.evaluate("() => localStorage.getItem('cpf_token') !== null") == true
    fun hasNonBlankStoredToken(): Boolean = page.evaluate("() => !!localStorage.getItem('cpf_token')?.trim()") == true

    fun visibleControlCount(): Int {
        val controls = loginContainer().locator(
            "a, area[href], button, input:not([type=hidden]), select, textarea, summary, " +
                "[role=button], [role=link], [role=checkbox], [role=switch], [role=menuitem], [role=tab], " +
                "[tabindex]:not([tabindex='-1']), [onclick], [contenteditable=true]",
        )
        return (0 until controls.count()).count { controls.nth(it).isVisible }
    }

    fun containsEmailField(): Boolean = card().locator("input[type=email]").count() != 0 ||
        card().getByText("Email", Locator.GetByTextOptions().setExact(true)).isVisible

    fun footerText(copyright: String, tagline: String): List<String> =
        listOf(copyright, tagline).map { exactText(it).innerText().trim() }

    fun footerFitsBelowCard(copyright: String, tagline: String): Boolean {
        val card = cardBox() ?: return false
        val copyrightLine = exactText(copyright)
        val taglineLine = exactText(tagline)
        val first = boxOf(copyrightLine) ?: return false
        val second = boxOf(taglineLine) ?: return false
        return first.y >= card.y + card.height && second.y >= first.y + first.height &&
            listOf(copyrightLine, taglineLine).all { it.evaluate(TEXT_FITS) == true }
    }

    fun formFitsCard(): Boolean {
        val card = cardBox() ?: return false
        val controls = credentialInputs() + submitButton()
        return !hasHorizontalScroll() && languageControlsFit() && controls.all {
            val box = boxOf(it) ?: return@all false
            box.x >= card.x && box.y >= card.y &&
                box.x + box.width <= card.x + card.width && box.y + box.height <= card.y + card.height
        }
    }

    fun waitForFieldStyles(): Boolean = waitUntil(2_000) {
        credentialInputs().all { field ->
            field.evaluate("e => e.getAnimations().every(a => a.playState !== 'running')") == true
        }
    }

    fun fieldStyles(): List<FieldStyle> = credentialInputs().map { field ->
        FieldStyle(
            listOf("top", "right", "bottom", "left").map { colorOf(field, "border-$it-color") },
            colorOf(field, "background-color"),
        )
    }

    fun feedbackVisible(text: String): Boolean = exactText(text).isVisible

    fun feedback(text: String): Feedback? {
        val error = exactText(text)
        val errorBox = boxOf(error) ?: return null
        val passwordBox = boxOf(passwordInput()) ?: return null
        return Feedback(
            error.innerText().trim(), colorOf(error, "color"),
            errorBox.x - passwordBox.x, errorBox.y - (passwordBox.y + passwordBox.height),
        )
    }

    private fun heading(): Locator =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(PRODUCT_NAME).setExact(true))

    private fun logo(): Locator =
        card().getByRole(AriaRole.IMG, Locator.GetByRoleOptions().setName(PRODUCT_NAME).setExact(true))

    private fun card(): Locator = heading().locator("xpath=ancestor::*[.//input[@type='password']][1]")

    private fun loginContainer(): Locator = card().locator("xpath=..")

    private fun languageControlsFit(): Boolean {
        val layout = boxOf(loginContainer()) ?: return false
        return listOf("EN", "VI").all { code ->
            val control = languageBox(code) ?: return@all false
            control.x >= layout.x && control.x + control.width <= layout.x + layout.width &&
                control.y >= layout.y && control.y + control.height <= layout.y + layout.height
        }
    }

    private fun exactText(text: String): Locator = page.getByText(text, Page.GetByTextOptions().setExact(true))

    private fun languageButton(code: String): Locator = page.getByRole(
        AriaRole.BUTTON, Page.GetByRoleOptions().setName(Pattern.compile("(?:^|\\s)$code$")),
    )

    private fun selectedState(button: Locator): Boolean? {
        val explicit = button.getAttribute("aria-pressed") ?: button.getAttribute("aria-selected")
        if (explicit != null) return explicit == "true"
        return button.getAttribute("data-state")?.let { it in setOf("active", "on", "checked") }
    }


    fun newTab(): LoginPage = LoginPage(page.context().newPage())

    fun navigation(): NavBarPage = NavBarPage(page)

    fun layout(): LayoutPage = LayoutPage(page)

    fun storedSessionToken(): String? = localStorageItem("cpf_token")?.takeIf { it.isNotBlank() }

    fun nativeValidation(): List<Boolean> = credentialInputs().map {
        it.evaluate("e => e.validationMessage.length > 0") == true
    }

    fun focusedInvalidFields(): List<Boolean> = credentialInputs().map {
        it.evaluate("e => e === document.activeElement && e.matches(':invalid')") == true
    }

    fun usernameHasFieldError(): Boolean = usernameInput().evaluate(
        """e => e.validationMessage.length > 0 || !!e.getAttribute('aria-errormessage') ||
            (e.getAttribute('aria-describedby') || '').split(/\s+/).some(id => {
                const description = document.getElementById(id);
                return description && (description.getAttribute('role') === 'alert' || description.getAttribute('aria-live')) &&
                    description.getClientRects().length > 0 && description.textContent.trim().length > 0;
            })""",
    ) == true

    fun autocompleteValues(): List<String?> = credentialInputs().map { it.getAttribute("autocomplete") }

    fun isHorizontallyCentered(): Boolean {
        val box = cardBox() ?: return false
        val width = page.evaluate("() => innerWidth") as Number
        return kotlin.math.abs(box.x + box.width / 2 - width.toDouble() / 2) <= 2
    }

    fun focusUsername(withTouch: Boolean) {
        val username = usernameInput()
        if (withTouch) username.tap() else username.focus()
    }

    fun blurUsername() = usernameInput().blur()

    fun isUsernameFocused(): Boolean = usernameInput().evaluate("e => document.activeElement === e") == true

    fun visualViewportScale(): Double =
        (page.evaluate("() => window.visualViewport?.scale ?? 1") as Number).toDouble()

    fun usernameFitsVisualViewport(): Boolean = usernameInput().evaluate(
        """e => {
            const box = e.getBoundingClientRect();
            const viewport = window.visualViewport;
            const left = viewport?.offsetLeft ?? 0;
            const top = viewport?.offsetTop ?? 0;
            const right = left + (viewport?.width ?? innerWidth);
            const bottom = top + (viewport?.height ?? innerHeight);
            return box.width > 0 && box.height > 0 &&
                box.left >= left && box.right <= right && box.top >= top && box.bottom <= bottom;
        }""",
    ) == true

    fun logoVisible(): Boolean = logo().isVisible

    fun errorFitsCard(text: String): Boolean {
        val card = cardBox() ?: return false
        val error = exactText(text)
        val box = boxOf(error) ?: return false
        return box.x >= card.x && box.x + box.width <= card.x + card.width && error.evaluate(TEXT_FITS) == true
    }

    fun scrollToFooter(copyright: String, tagline: String): Boolean {
        exactText(tagline).scrollIntoViewIfNeeded()
        return footerFitsBelowCard(copyright, tagline)
    }

    fun openMobileMenu() = mobileMenu().click()

    fun mobileMenuVisible(): Boolean = mobileMenu().isVisible

    /** Sidebar trên mobile không có nút thu gọn; đo phần navigation trong viewport. */
    fun isMobileSidebarVisible(): Boolean = page.getByRole(AriaRole.NAVIGATION).evaluateAll(
        """els => els.some(e => {
            const r = e.getBoundingClientRect();
            return r.width > 0 && r.height > 0 && r.right > 1 && r.left < innerWidth &&
                r.bottom > 0 && r.top < innerHeight;
        })""",
    ) == true

    fun mobileSidebarOverlaysContent(): Boolean = page.getByRole(AriaRole.NAVIGATION).first().evaluate(
        """e => { for (let node = e; node; node = node.parentElement) {
            const style = getComputedStyle(node);
            if (style.position === 'fixed' || style.position === 'absolute') {
                const box = node.getBoundingClientRect();
                if (box.left <= 1 && box.right > 1 && box.width < innerWidth && box.height > 0) return true;
            }
        }
        return false; }""",
    ) == true

    private fun mobileMenu(): Locator = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(
        Pattern.compile("^(open (menu|sidebar|navigation)|toggle (menu|sidebar|navigation)|menu|mở (menu|thanh bên))$", Pattern.CASE_INSENSITIVE),
    )).or(page.locator("button").filter(Locator.FilterOptions().setHas(page.locator("svg.lucide-menu")))).first()

    fun observeDialogs(action: () -> Unit): Int {
        var dialogs = 0
        val listener = Consumer<Dialog> { dialog ->
            dialogs++
            dialog.dismiss()
        }
        page.onDialog(listener)
        try {
            action()
            return dialogs
        } finally {
            page.offDialog(listener)
        }
    }

    /**
     * Theo dõi dấu hiệu giao diện được bảo vệ từ trước khi script ứng dụng tải.
     * Chỉ trả về cờ quan sát được và hủy listener với tab khi test kết thúc.
     */
    private var protectedUiSeen = false
    private var protectedUiWatcherInstalled = false

    fun watchProtectedUi() {
        protectedUiSeen = false
        if (protectedUiWatcherInstalled) return
        page.exposeFunction("__swineFarmReportProtectedUi") {
            protectedUiSeen = true
            null
        }
        protectedUiWatcherInstalled = true
        page.addInitScript("""(() => {
            window.__swineFarmProtectedUiSeen = false;
            const protectedHeadings = /^(dashboard|ai events|camera wall|camera management|user management)$/i;
            function observe(records = []) {
                const containsProtected = element => element.nodeType === Node.ELEMENT_NODE &&
                    (element.matches('nav, [role=navigation], table tbody tr, video, canvas') ||
                    element.querySelector('nav, [role=navigation], table tbody tr, video, canvas') ||
                    [element, ...element.querySelectorAll('h1,h2,[role=heading]')].some(node =>
                        node.matches('h1,h2,[role=heading]') && protectedHeadings.test(node.textContent.trim())));
                if (!window.__swineFarmProtectedUiSeen && (records.some(record => [...record.addedNodes].some(containsProtected)) ||
                    (document.body && containsProtected(document.body)))) {
                    window.__swineFarmProtectedUiSeen = true;
                    window.__swineFarmReportProtectedUi?.();
                }
            }
            new MutationObserver(observe).observe(document, {childList: true, subtree: true, characterData: true});
            document.addEventListener('DOMContentLoaded', () => observe(), {once: true});
        })()""")
    }

    fun didShowProtectedUi(): Boolean =
        protectedUiSeen || page.evaluate("() => window.__swineFarmProtectedUiSeen !== false") == true

    fun authenticatedAt(path: String, timeout: Number = 10_000): Boolean =
        waitForPath(path, timeout) && layout().waitForBell(timeout) && !isFormVisible()

    fun waitOnLoginPage(timeout: Number = 10_000): Boolean = waitForPath(PATH, timeout) && waitForForm(timeout)

    fun clickLoginAndWait(expectedPath: String, timeout: Number = 10_000): Boolean {
        val started = System.nanoTime()
        submitByClick()
        val remaining = timeout.toLong() - (System.nanoTime() - started) / 1_000_000
        return remaining > 0 && waitForPath(expectedPath, remaining)
    }

    fun sessionExpiredNoticeVisible(): Boolean = page.getByText(
        Pattern.compile("session (has )?expired|phiên (đã )?hết hạn", Pattern.CASE_INSENSITIVE),
    ).first().isVisible

    fun eventTableVisible(): Boolean = page.getByRole(AriaRole.TABLE).first().isVisible

    fun clickDashboardIfStillAuthenticated() {
        if (currentPath() == PATH) return
        try {
            page.getByRole(AriaRole.LINK, Page.GetByRoleOptions().setName("Dashboard").setExact(true))
                .click(Locator.ClickOptions().setTimeout(4_000.0))
        } catch (e: TimeoutError) {
            if (currentPath() != PATH) throw e
        }
    }

    fun browserStorageContains(value: String): Boolean =
        withRedactedPlaywrightError("Không kiểm tra được browser storage") {
            page.evaluate(
                """needle => [localStorage, sessionStorage].some(storage =>
                    Object.entries(storage).some(([key, value]) => key.includes(needle) || value.includes(needle)))""",
                value,
            ) == true
        }

    fun addressContains(value: String): Boolean = containsSecret(page.url(), value)

    /** Chỉ lưu cờ vi phạm. Không trả URL, body, header hay console có thể chứa mật khẩu. */
    class LoginTraffic {
        var loginPosts = 0
            internal set
        var loginBodyHasPassword = false
            internal set
        var loginHttps = true
            internal set
        var requestLeak = false
            internal set
        var responseLeak = false
            internal set
        var consoleLeak = false
            internal set
        var incomplete = false
            internal set
        internal var completedLogins = 0
    }

    fun inspectLoginTraffic(password: String, action: () -> Unit): LoginTraffic {
        val result = LoginTraffic()
        val pendingLogin = mutableSetOf<Request>()
        val requestListener = Consumer<Request> { request ->
            val expected = request.method() == "POST" && NetworkRecorder.pathOf(request.url()) == LOGIN_API
            val hasPasswordInBody = containsSecret(request.postData().orEmpty(), password)
            if (expected) {
                result.loginPosts++
                pendingLogin += request
                result.loginBodyHasPassword = result.loginBodyHasPassword || hasPasswordInBody
                result.loginHttps = result.loginHttps && URI.create(request.url()).scheme.equals(HTTPS_SCHEME, ignoreCase = true)
            }
            runCatching {
                result.requestLeak = result.requestLeak || containsSecret(request.url(), password) ||
                    request.allHeaders().any { (key, value) ->
                        containsSecret(key, password) || containsSecret(value, password)
                    } || (!expected && hasPasswordInBody)
            }.onFailure { result.incomplete = true }
        }
        val finishListener = Consumer<Request> { request ->
            val isLogin = pendingLogin.remove(request)
            runCatching {
                val response = request.response()
                if (response != null && response.status() !in 300..399 && response.status() != 204) {
                    result.responseLeak = result.responseLeak || containsSecret(response.text(), password)
                }
                if (isLogin && response != null) result.completedLogins++
            }.onFailure { result.incomplete = true }
        }
        val consoleListener = Consumer<ConsoleMessage> { message ->
            result.consoleLeak = result.consoleLeak || containsSecret(message.text(), password)
        }
        page.onRequest(requestListener)
        page.onRequestFinished(finishListener)
        page.onConsoleMessage(consoleListener)
        try {
            action()
            waitUntil(500) { result.requestLeak || result.responseLeak || result.consoleLeak }
            result.incomplete = result.incomplete || pendingLogin.isNotEmpty() || result.completedLogins != result.loginPosts
            return result
        } finally {
            page.offConsoleMessage(consoleListener)
            page.offRequestFinished(finishListener)
            page.offRequest(requestListener)
        }
    }

    private fun containsSecret(text: String, value: String): Boolean =
        text.contains(value) || runCatching { URLDecoder.decode(text, Charsets.UTF_8).contains(value) }.getOrDefault(false)

    // Locator theo aria snapshot: textbox "Username" (ô đầu), textbox "Password" (type=password), button "Sign In".
    // Ô mật khẩu tìm theo type để dùng được cả khi nhãn đổi theo ngôn ngữ.
    private fun credentialInputs(): List<Locator> = listOf(usernameInput(), passwordInput())

    private fun usernameInput(): Locator = page.getByRole(AriaRole.TEXTBOX).first()

    private fun passwordInput(): Locator = page.locator("input[type=password]").first()

    private fun submitButton(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(SUBMIT_NAME))

    companion object {
        const val PATH = "/login"
        const val LOGIN_API = "/api/auth/login"
        private const val HTTPS_SCHEME = "https"
        private const val PRODUCT_NAME = "CP Swine Farm System"
        private const val TEXT_FITS = """e => {
            const range = document.createRange(); range.selectNodeContents(e);
            const clips = [];
            for (let p = e; p; p = p.parentElement) {
                const s = getComputedStyle(p);
                clips.push([s.overflowX !== 'visible', s.overflowY !== 'visible', p.getBoundingClientRect()]);
            }
            return [...range.getClientRects()].every(r =>
                r.width > 0 && r.height > 0 && r.left >= 0 && r.top >= 0 &&
                r.right <= innerWidth && r.bottom <= innerHeight &&
                clips.every(([x,y,b]) => (!x || (r.left >= b.left && r.right <= b.right)) &&
                    (!y || (r.top >= b.top && r.bottom <= b.bottom))));
        }"""
        private val SUBMIT_NAME: Pattern = Pattern.compile("^(sign in|đăng nhập)$", Pattern.CASE_INSENSITIVE)
    }
}
