package com.nextrobotics.swinefarm.pages.common

import com.google.gson.JsonParser
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.Response
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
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

    fun fillUsername(value: String) = fillCredential(usernameInput(), value, "tên đăng nhập")

    fun fillPassword(value: String) = fillCredential(passwordInput(), value, "mật khẩu")

    /** Chỉ giữ tên điều khiển trong lỗi, vì Playwright có thể kèm giá trị điền. */
    private fun fillCredential(input: Locator, value: String, field: String) {
        try {
            input.fill(value)
        } catch (_: PlaywrightException) {
            throw IllegalStateException("Không điền được ô $field")
        }
    }

    fun submitByClick() = submitButton().click()

    fun submitByEnter() = passwordInput().press("Enter")

    /** Bắt response `POST /api/auth/login` do [action] gây ra. Không giữ request body. */
    fun loginResponse(action: () -> Unit): ApiResult {
        val response = waitForLoginResponse(action)
        return ApiResult(response.status(), response.text())
    }

    private fun waitForLoginResponse(action: () -> Unit): Response = page.waitForResponse(Predicate<Response> {
        it.request().method() == "POST" && NetworkRecorder.pathOf(it.url()) == LOGIN_API
    }) { action() }

    data class LoginRequestMetadata(val status: Int, val payloadKeys: Set<String>?)

    /** Chỉ trả status và tên khóa JSON. Giá trị của request/response không đi vào kết quả test. */
    fun loginRequestMetadata(action: () -> Unit): LoginRequestMetadata {
        val response = waitForLoginResponse(action)
        val payloadKeys = runCatching {
            JsonParser.parseString(response.request().postData()).asJsonObject.keySet().toSet()
        }.getOrNull()
        return LoginRequestMetadata(response.status(), payloadKeys)
    }

    data class Field(val label: String, val placeholder: String?, val type: String?)
    data class Feedback(val text: String, val color: CssColor.Rgba, val xFromPassword: Double, val yFromPassword: Double)
    data class FieldStyle(val borders: List<CssColor.Rgba>, val background: CssColor.Rgba)
    data class Logo(val yellow: Int, val red: Int, val yellowCorners: Int, val corners: Int)

    fun fields(): List<Field> = listOf(usernameInput(), passwordInput()).map { input ->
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
    fun passwordMatches(value: String): Boolean = passwordInput().evaluate("(e, v) => e.value === v", value) == true
    fun passwordFocused(): Boolean = passwordInput().evaluate("e => e === document.activeElement") == true
    fun submitText(): String = submitButton().innerText().trim()
    fun cardBox(): BoundingBox? = boxOf(card())
    fun pageText(): String = page.locator("body").innerText()

    fun pageBackground(): CssColor.Rgba {
        val shell = card().locator("xpath=..")
        return effectiveBackground(shell)
    }

    fun headingText(): String = heading().innerText().trim()
    fun subtitleText(): String = heading().locator("xpath=following-sibling::*[1]").innerText().trim()
    fun cardText(): String = card().innerText()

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

    fun switchLanguage(code: String, touch: Boolean = false) {
        val button = languageButton(code)
        if (touch) button.tap() else button.click()
    }

    fun languageStorage(): String? = localStorageItem("cpf_lang")
    fun hasStoredToken(): Boolean = page.evaluate("() => localStorage.getItem('cpf_token') !== null") == true
    fun hasNonBlankStoredToken(): Boolean = page.evaluate("() => !!localStorage.getItem('cpf_token')?.trim()") == true

    fun visibleControlCount(): Int {
        val controls = card().locator(
            "a, area[href], button, input:not([type=hidden]), select, textarea, summary, " +
                "[role=button], [role=link], [role=checkbox], [role=switch], [role=menuitem], [role=tab], " +
                "[tabindex]:not([tabindex='-1']), [onclick], [contenteditable=true]",
        )
        return (0 until controls.count()).count { controls.nth(it).isVisible }
    }

    fun containsEmailField(): Boolean = card().locator("input[type=email]").count() != 0 ||
        card().getByText("Email", Locator.GetByTextOptions().setExact(true)).isVisible

    fun hasFooterLine(text: String): Boolean {
        val footer = boxOf(exactText(text)) ?: return false
        val body = cardBox() ?: return false
        return footer.y >= body.y + body.height - 1
    }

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

    data class ComponentPosition(val x: Double, val y: Double)

    fun languageComponentPositions(copyright: String, tagline: String): List<ComponentPosition?> =
        listOf(
            position(heading(), centered = true),
            position(heading().locator("xpath=following-sibling::*[1]"), centered = true),
            labelPosition(usernameInput()),
            position(usernameInput()),
            labelPosition(passwordInput()),
            position(passwordInput()),
            position(submitButton(), centered = true),
            position(languageButton("EN")),
            position(languageButton("VI")),
            position(exactText(copyright), centered = true),
            position(exactText(tagline), centered = true),
        )

    private fun position(locator: Locator, centered: Boolean = false): ComponentPosition? =
        boxOf(locator)?.let { ComponentPosition(it.x + if (centered) it.width / 2 else 0.0, it.y) }

    private fun labelPosition(input: Locator): ComponentPosition? {
        val coords = input.evaluate(
            """e => {
                const label = e.labels?.[0] || document.getElementById((e.getAttribute('aria-labelledby') || '').split(/\s+/)[0]);
                if (!label || !label.innerText.trim()) return null;
                const b = label.getBoundingClientRect();
                return b.width && b.height ? [b.left, b.top] : null;
            }""",
        ) as? List<*> ?: return null
        return ComponentPosition((coords[0] as Number).toDouble(), (coords[1] as Number).toDouble())
    }

    fun formFitsCard(): Boolean {
        val card = cardBox() ?: return false
        val controls = listOf(usernameInput(), passwordInput(), submitButton(), languageButton("EN"), languageButton("VI"))
        return !hasHorizontalScroll() && controls.all {
            val box = boxOf(it) ?: return@all false
            box.x >= card.x && box.y >= card.y &&
                box.x + box.width <= card.x + card.width && box.y + box.height <= card.y + card.height
        }
    }

    fun waitForFieldStyles(): Boolean = waitUntil(2_000) {
        listOf(usernameInput(), passwordInput()).all { field ->
            field.evaluate("e => e.getAnimations().every(a => a.playState !== 'running')") == true
        }
    }

    fun fieldStyles(): List<FieldStyle> = listOf(usernameInput(), passwordInput()).map { field ->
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

    private fun exactText(text: String): Locator = page.getByText(text, Page.GetByTextOptions().setExact(true))

    private fun languageButton(code: String): Locator = page.getByRole(
        AriaRole.BUTTON, Page.GetByRoleOptions().setName(Pattern.compile("(?:^|\\s)$code$")),
    )

    private fun selectedState(button: Locator): Boolean? {
        val explicit = button.getAttribute("aria-pressed") ?: button.getAttribute("aria-selected")
        if (explicit != null) return explicit == "true"
        return button.getAttribute("data-state")?.let { it in setOf("active", "on", "checked") }
    }

    // Locator theo aria snapshot: textbox "Username" (ô đầu), textbox "Password" (type=password), button "Sign In".
    // Ô mật khẩu tìm theo type để dùng được cả khi nhãn đổi theo ngôn ngữ.
    private fun usernameInput(): Locator = page.getByRole(AriaRole.TEXTBOX).first()

    private fun passwordInput(): Locator = page.locator("input[type=password]").first()

    private fun submitButton(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(SUBMIT_NAME))

    companion object {
        const val PATH = "/login"
        const val LOGIN_API = "/api/auth/login"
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
