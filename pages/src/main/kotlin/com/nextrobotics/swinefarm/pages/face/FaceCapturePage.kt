package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.Frame
import com.nextrobotics.swinefarm.pages.common.Paint
import java.nio.file.Path
import java.util.regex.Pattern

/** Khối chụp, tải ảnh khuôn mặt ở form đăng ký thủ công và trong hộp sửa hồ sơ. */
class FaceCapturePage(tab: Page? = null) : FaceScreenPage(tab) {

    enum class Button(internal val text: Pattern) { CAPTURE(exactly("Capture Face")), RETAKE(exactly("Retake")) }

    /** Nhãn kết quả sau khi chụp; vị trí tính trong khung ảnh. */
    data class Label(val text: String, val paint: Paint, val atBottomCenter: Boolean, val rounded: Boolean)

    fun isShown(): Boolean = buttonLocator(Button.CAPTURE).or(buttonLocator(Button.RETAKE)).first().isVisible

    fun hasTitle(): Boolean = panelTitle().isVisible

    /** Icon camera nằm bên phải tiêu đề khối. */
    fun hasCameraIcon(): Boolean = area().locator("svg[class*='lucide-camera'], svg[class*='lucide-video'], svg[class*='lucide-cctv']")
        .all().any { icon -> (shownBox(icon)?.x ?: 0.0) > (shownBox(panelTitle())?.x ?: Double.MAX_VALUE) }

    fun panelBox() = shownBox(area())

    fun button(button: Button): ControlState? = stateOf(buttonLocator(button))

    fun press(button: Button) = buttonLocator(button).first().click()

    /** Khung hướng dẫn 4 dòng dưới nút chụp. */
    fun advice(): Frame? = area().getByText(exactly(ADVICE.first())).filter(visible()).first()
        .locator("xpath=ancestor::*[contains(@class,'border')][1]").takeIf { it.isVisible }?.let(::frame)

    /** Viền khung ảnh: đỏ khi ảnh không hợp lệ, xanh khi đạt. */
    fun frameBorder(): CssColor.Rgba? =
        screen().locator("xpath=ancestor-or-self::*[contains(@class,'border')][1]").takeIf { it.isVisible }?.let { colorOf(it, "border-top-color") }

    /** null khi khung ảnh không có nhãn nền màu. */
    fun label(): Label? {
        val label = screen().locator("[class*='bg-red-']:visible, [class*='bg-green-']:visible")
            .filter(Locator.FilterOptions().setHasText(Pattern.compile("\\S{2,}"))).last()
        val box = shownBox(label) ?: return null
        val frame = shownBox(screen()) ?: return null
        val middle = box.x + box.width / 2 - (frame.x + frame.width / 2)
        return Label(
            label.innerText().trim(), paintOf(label), middle in -5.0..5.0 && box.y > frame.y + frame.height / 2,
            label.evaluate("e => parseFloat(getComputedStyle(e).borderTopLeftRadius) > 0") == true,
        )
    }

    /** Màu khung chữ nhật quanh khuôn mặt; null khi không vẽ khung. */
    fun faceBox(): Paint? = screen().locator("div[class*='absolute'][class*='border']:visible, svg rect:visible").all()
        .filter { it.innerText().isBlank() }.map(::paintOf).firstOrNull { it.background.a in 1..254 }

    /** Ảnh vừa chụp đang hiện thay cho video. */
    fun showsPhoto(): Boolean = screen().locator("img, canvas").first().isVisible

    // ── Tải ảnh lên ───────────────────────────────────────────────────────────

    /** Có ô chọn tệp, kể cả khi ô nằm ẩn sau nút của web. */
    fun acceptsUpload(): Boolean = fileInput().count() > 0

    fun upload(photo: Path) = chooseFile(fileInput().first(), photo)

    /** Chỉ cho phép thao tác đọc và API xác thực ảnh không lưu dữ liệu trong lúc kiểm nút đăng ký. */
    fun prepareWithoutSaving(origin: String, validationPath: String?, action: () -> Unit): Int {
        var blocked = 0
        val allRequests = "**/*"
        val filter = java.util.function.Consumer<com.microsoft.playwright.Route> { route ->
            val request = route.request()
            val isValidation = validationPath != null && request.method() == "POST" &&
                request.url().substringBefore('?') == origin + validationPath
            if (request.method() in setOf("GET", "HEAD", "OPTIONS") || isValidation) {
                route.fallback()
            } else {
                blocked++
                route.abort()
            }
        }
        page.route(allRequests, filter)
        try {
            action()
        } finally {
            page.unroute(allRequests, filter)
        }
        return blocked
    }


    /** Lý do ảnh bị từ chối: nhãn nền đỏ trong khung ảnh, hoặc dòng chữ đỏ trong khối; null khi không có. */
    fun problem(): String? = label()?.takeIf { it.paint.background.isRed }?.text
        ?: area().locator("p:visible, span:visible, small:visible, div:visible, li:visible").all().firstOrNull {
            it.innerText().trim().length > 1 && it.evaluate("e => e.childElementCount === 0 && !e.closest('button')") == true && colorOf(it, "color").isRed
        }?.innerText()?.trim()

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun fileInput(): Locator = area().locator("input[type=file]")

    override fun area(): Locator {
        val dialog = page.locator("[role=dialog]:visible").first()
        return if (dialog.isVisible) dialog else panel(exactly(TITLE))
    }

    private fun panelTitle(): Locator = content().getByText(exactly(TITLE)).filter(visible()).first()

    private fun buttonLocator(button: Button): Locator = area().button(button.text)

    companion object {
        const val TITLE = "FACE CAPTURE"
        val ADVICE = listOf(
            "Position face within the guide oval", "Ensure good lighting on the face",
            "Look directly at the camera", "Remove sunglasses or face coverings",
        )
    }
}
