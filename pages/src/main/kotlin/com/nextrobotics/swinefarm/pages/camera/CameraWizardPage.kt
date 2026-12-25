package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TextMatch
import java.util.regex.Pattern

class CameraWizardPage(tab: Page) : BasePage(tab) {
    data class CameraFixture(
        val name: String,
        val id: String,
        val zone: String,
        val vendor: String,
        val ip: String,
        val port: String,
        val username: String,
        val password: String,
        val mainStream: String? = null,
    ) {
        override fun toString(): String = "CameraFixture"
    }

    fun open() = button(ADD).click()

    fun isOpen(): Boolean = wizard().isVisible

    fun fillBasics(fixture: CameraFixture) {
        fillBasics(Basics(fixture.name, fixture.id, fixture.zone, fixture.vendor))
    }

    data class Basics(val name: String, val id: String, val zone: String, val vendor: String)

    fun fillBasics(data: Basics) {
        field(NAME).fill(data.name)
        field(ID).fill(data.id)
        field(ZONE).selectOption(SelectOption().setLabel(data.zone))
        field(VENDOR).fill(data.vendor)
    }

    fun basics(): Basics = Basics(field(NAME).inputValue(), field(ID).inputValue(),
        field(ZONE).locator("option:checked").innerText().trim(), field(VENDOR).inputValue())

    fun changeId(value: String) = field(ID).fill(value)
    fun changeName(value: String) = field(NAME).fill(value)
    fun infoFieldsEmpty(): Boolean =
        wizard().locator("input:visible, select:visible, textarea:visible").all()
            .filter { it.isEditable }.all { it.inputValue().isEmpty() }

    fun stepsFit(): Boolean = Step.entries.all { step ->
        val label = resultLabel(step.title)
        val labelBox = visibleBox(label)
        val frame = bounds()
        labelBox != null && frame != null && labelBox.x >= frame.x - 1 &&
            labelBox.x + labelBox.width <= frame.x + frame.width + 1
    }

    private fun visibleBox(locator: Locator): BoundingBox? = locator.takeIf { it.isVisible }?.boundingBox()

    fun infoVisible(): Boolean = field(ID).isVisible && field(NAME).isVisible
    fun connectionsVisible(): Boolean = field(PROTOCOL).isVisible && field(IP).isVisible
    fun validationVisible(text: String): Boolean = wizard().getByText(text, Locator.GetByTextOptions().setExact(true)).isVisible
    fun idBorder() = colorOf(field(ID), "border-top-color")
    fun nameBorder() = colorOf(field(NAME), "border-top-color")
    fun completedStepColor() = colorOf(stepBar().locator(STEP_TICK).first(), "stroke")
    fun footerButtons(): List<String> = wizard().locator("button:visible").allInnerTexts().map(String::trim).filter(String::isNotEmpty)
    fun nextColor() = colorOf(footer(NEXT), "background-color")
    fun previous(label: String) = wizard().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true)).click()
    fun fitsWithFooter(): Boolean {
        val bounds = com.nextrobotics.swinefarm.pages.common.CompatibilityPage
        return wizard().evaluate(bounds.FITS) == true && listOf(CANCEL, NEXT).all {
            val control = footer(it)
            control.isVisible && control.evaluate(bounds.REACHABLE) == true
        }
    }

    fun cancel() = footer(CANCEL).click()
    fun ipValue(): String = field(IP).inputValue()
    fun portValue(): String = field(PORT).inputValue()
    fun enterIp(value: String) = field(IP).fill(value)
    fun enterPort(value: String) = field(PORT).fill(value)
    fun ipErrorVisible(text: String): Boolean = field(IP).locator("..").getByText(text).isVisible
    fun protocols(): List<String> = field(PROTOCOL).locator("option").allInnerTexts().map(String::trim)
    fun protocol(): String = field(PROTOCOL).locator("option:checked").innerText().trim()
    fun selectProtocol(label: String) = field(PROTOCOL).selectOption(SelectOption().setLabel(label))
    fun connectionLabels(): List<String> = wizard().locator("label:visible").allInnerTexts().map(String::trim)
    private fun named(label: String) = field(Pattern.compile("^" + TextMatch.escape(label) + "$"))
    fun placeholder(label: String): String? = named(label).getAttribute("placeholder")
    fun visibleField(label: String): Boolean = named(label).isVisible
    fun enterField(label: String, value: String) = named(label).fill(value)
    fun typeChannel(label: String, value: String): String {
        val input = named(label)
        input.pressSequentially(value)
        return input.inputValue()
    }

    fun fillConnection(fixture: CameraFixture) = withRedactedInput {
        field(IP).fill(fixture.ip)
        field(PORT).fill(fixture.port)
        fixture.mainStream?.let { field(MAIN_STREAM).fill(it) }
    }

    fun fillAuthentication(fixture: CameraFixture) = enterCredentials(fixture.username, fixture.password)

    fun enterCredentials(username: String, secret: String) = withRedactedInput {
        field(USER).fill(username)
        field(PASSWORD).fill(secret)
    }

    private inline fun withRedactedInput(action: () -> Unit) {
        try {
            action()
        } catch (_: PlaywrightException) {
            throw IllegalStateException("Không điền được dữ liệu kết nối camera")
        }
    }

    enum class Step(val title: String) {
        INFO("Camera Info"), CONNECTION("Connections"), AUTH("Authentications"), AI("AI & Edge"), CONFIRM("Confirm"),
    }

    data class StepMark(
        val title: String,
        val number: String,
        val background: CssColor.Rgba,
        val color: CssColor.Rgba,
        val tickColor: CssColor.Rgba?,
        val round: Boolean,
    )

    data class ResultStyle(
        val background: CssColor.Rgba, val title: CssColor.Rgba, val detail: CssColor.Rgba, val icon: CssColor.Rgba,
        val checkIcon: Boolean, val directlyBelow: Boolean,
    )

    data class ModelStyle(val background: CssColor.Rgba, val border: CssColor.Rgba, val check: CssColor.Rgba)

    fun at(step: Step): Boolean = when (step) {
        Step.INFO -> infoVisible()
        Step.CONNECTION -> connectionsVisible()
        Step.AUTH -> field(AUTH_TYPE).isVisible
        Step.AI -> hasAiStep()
        Step.CONFIRM -> footer(CONFIRM).isVisible
    }

    fun close() = footer(CLOSE).click()
    fun headingText(): String? = wizardTitle().takeIf { it.isVisible }?.innerText()?.trim()
    fun closeBox(): BoundingBox? = footer(CLOSE).takeIf { it.isVisible }?.boundingBox()
    fun bounds() = wizard().boundingBox()
    fun subtitle(): String? = wizardTitle().locator("xpath=following-sibling::*[1]").allInnerTexts().singleOrNull()?.trim()
    fun text(): String = wizard().innerText()
    fun zoneOptions(): List<String> = field(ZONE).locator("option").all().filter { it.getAttribute("value")?.isNotBlank() == true }
        .map { it.textContent().trim() }
    fun fieldValue(label: String): String = named(label).inputValue()
    fun idReadOnly(): Boolean = field(ID).let { it.isDisabled || it.getAttribute("readonly") != null }
    fun tryChangeId() {
        val id = field(ID)
        if (id.isEnabled) id.press("End").also { id.press("X") }
    }
    fun idBackground() = colorOf(field(ID), "background-color")
    fun idColor() = colorOf(field(ID), "color")
    fun stepMarks(): List<StepMark> = stepBar().getByText(STEP_LABELS)
        .filter(Locator.FilterOptions().setVisible(true)).all().mapNotNull { label ->
            val badge = label.locator("xpath=preceding-sibling::*[1]")
            if (!badge.isVisible) return@mapNotNull null
            val tick = badge.locator(STEP_TICK).takeIf { it.isVisible }
            StepMark(
                label.innerText().trim(), badge.innerText().trim(),
                colorOf(badge, "background-color"), colorOf(label, "color"), tick?.let { colorOf(it, "stroke") },
                badge.evaluate("b => parseFloat(getComputedStyle(b).borderRadius) >= b.clientHeight / 2") == true,
            )
        }

    fun stepSeparators(): Int = stepBar().locator("svg.lucide-chevron-right:visible").count()

    private fun stepBar(): Locator {
        val panel = wizard()
        val info = panel.getByText(Step.INFO.title, Locator.GetByTextOptions().setExact(true))
        val group = info.locator("xpath=ancestor::*[.//*[normalize-space()='${Step.CONFIRM.title}']][1]")
        return panel.locator("*").and(group).first()
    }
    fun authType(label: String) = field(AUTH_TYPE).selectOption(SelectOption().setLabel(label))
    fun authTypes(): List<String> = field(AUTH_TYPE).locator("option").allTextContents().map(String::trim)
    fun credentialsVisible(): Pair<Boolean, Boolean> = field(USER).isVisible to field(PASSWORD).isVisible
    fun credentialsEmpty(): Boolean = field(USER).inputValue().isEmpty() && field(PASSWORD).inputValue().isEmpty()
    fun credentialsMasked(): Boolean = field(PASSWORD).getAttribute("type") == "password"
    fun credentialPlaceholders(): List<String?> = listOf(field(USER), field(PASSWORD)).map { it.getAttribute("placeholder") }
    fun checkAuthentication() = footer(CHECK_AUTH).click()
    fun checkStream() = footer(CHECK_STREAM).click()
    fun checkColor(authentication: Boolean) = colorOf(footer(if (authentication) CHECK_AUTH else CHECK_STREAM), "background-color")
    fun streamCheckOutlined(): Boolean = colorOf(footer(CHECK_STREAM), "border-top-color").a > 0
    fun resultVisible(label: String): Boolean = resultLabel(label).isVisible
    fun resultStyle(label: String): ResultStyle? {
        val title = resultLabel(label)
        if (!title.isVisible) return null
        val container = title.locator("xpath=ancestor::*[.//svg and .//p][1]")
        val detail = title.locator("xpath=following-sibling::*[1]")
        val icon = container.locator("svg").first()
        if (!detail.isVisible || !icon.isVisible) return null
        val button = boxOf(footer(CHECK_AUTH))
        val box = boxOf(container)
        return ResultStyle(colorOf(container, "background-color"), colorOf(title, "color"), colorOf(detail, "color"),
            colorOf(icon, "color"), icon.getAttribute("class").orEmpty().contains("lucide-check"),
            box != null && button != null && box.y >= button.y + button.height - 1)
    }
    fun resultDetailContains(label: String, vararg contents: String): Boolean =
        resultLabel(label).locator("xpath=following-sibling::*[1]").allInnerTexts().singleOrNull()
            ?.let { detail -> contents.all(detail::contains) } == true
    fun modelNames(): List<String> = wizard().locator("label:visible:has(input[type=checkbox]), button[role=checkbox]:visible")
        .allInnerTexts().map { it.lineSequence().firstOrNull().orEmpty().trim() }
    fun modelHasIconAndCheckbox(name: String): Boolean {
        val card = modelCard(name)
        return card.locator("svg:visible").first().isVisible && checkbox(card).isVisible
    }
    fun modelSelected(name: String): Boolean = checkbox(modelCard(name)).let {
        if (it.getAttribute("role") == "checkbox") it.getAttribute("aria-checked") == "true" else it.isChecked
    }
    fun setModel(name: String, selected: Boolean) {
        if (modelSelected(name) != selected) modelCard(name).click()
    }
    fun selectionCounter(count: Int): Boolean {
        val title = resultLabel("Select AI Models")
        if (!title.isVisible) return false
        val header = title.locator("xpath=..")
        return Regex("\\b$count\\b").containsMatchIn(header.innerText()) && selectedModels() == count
    }

    fun confirmedModels(names: Set<String>, countLabel: String): Boolean =
        resultVisible(countLabel) && names.all(::modelBadgeIsPurple)

    fun selectedModels(): Int = modelNames().count(::modelSelected)
    fun modelStyle(name: String): ModelStyle {
        val card = modelCard(name)
        val box = checkbox(card)
        return ModelStyle(colorOf(card, "background-color"), colorOf(card, "border-top-color"),
            colorOf(box, if (box.getAttribute("role") == "checkbox") "background-color" else "accent-color"))
    }
    fun previewInOrder(heading: String, labels: List<String>): Boolean {
        val title = resultLabel(heading)
        val preview = title.locator("xpath=following-sibling::*[1]")
        if (!preview.isVisible) return false
        val children = preview.locator(":scope > *:visible").all()
        return children.filterNot { it.evaluate("e => e.matches('svg')") == true }
            .map { it.innerText().trim() } == labels &&
            preview.locator("svg.lucide-chevron-right:visible").count() == labels.size - 1
    }
    fun submitDisabled(): Boolean = footer(CONFIRM).let { it.isVisible && it.getAttribute("disabled") != null && !it.isEnabled }
    fun submitEnabled(): Boolean = footer(CONFIRM).isVisible && footer(CONFIRM).isEnabled
    fun confirmStyle() = colorOf(footer(CONFIRM), "background-color")
    fun confirmIcon(): String? = footer(CONFIRM).locator("svg").first().getAttribute("class")
    fun confirm() = footer(CONFIRM).click()
    data class InfoField(val label: String, val box: BoundingBox?, val tag: String, val type: String?)

    fun infoFields(): List<InfoField> = wizard().locator("label:visible").all().map { label ->
        val input = label.locator("xpath=parent::*").locator("input,select,textarea").first()
        val layout = if (input.isVisible) visibleBox(input) else visibleBox(label.locator("xpath=.."))
        InfoField(label.innerText().trim(), layout,
            if (input.isVisible) input.evaluate("e => e.tagName").toString() else "",
            if (input.isVisible) input.evaluate("e => e.type || null") as? String else null)
    }

    fun summaryCheckHasState(checkLabel: String, state: String): Boolean {
        val value = summaryValue(checkLabel) ?: return false
        return value.innerText().trim() == state ||
            value.getByText(state, Locator.GetByTextOptions().setExact(true)).filter(Locator.FilterOptions().setVisible(true)).count() == 1
    }

    fun summaryCheckStyle(checkLabel: String, state: String): Pair<CssColor.Rgba, CssColor.Rgba>? {
        val value = summaryValue(checkLabel) ?: return null
        val badge = value.getByText(state, Locator.GetByTextOptions().setExact(true))
            .filter(Locator.FilterOptions().setVisible(true))
        val target = if (badge.count() == 1) badge else value.takeIf { it.innerText().trim() == state } ?: return null
        return colorOf(target, "background-color") to colorOf(target, "color")
    }

    fun summaryColumnBox(heading: String, labels: List<String>): BoundingBox? {
        val title = wizard().getByText(heading, Locator.GetByTextOptions().setExact(true))
            .filter(Locator.FilterOptions().setVisible(true))
        if (title.count() != 1) return null
        val column = title.locator("xpath=ancestor::*[ancestor::*[@role='dialog']]").all().asReversed().firstOrNull { ancestor ->
            labels.all { label ->
                ancestor.getByText(label, Locator.GetByTextOptions().setExact(true))
                    .filter(Locator.FilterOptions().setVisible(true)).count() == 1
            }
        }
        return column?.let(::visibleBox)
    }

    private fun summaryValue(label: String): Locator? {
        val row = wizard().getByText(label, Locator.GetByTextOptions().setExact(true))
            .filter(Locator.FilterOptions().setVisible(true))
        if (row.count() != 1) return null
        return row.locator("xpath=following-sibling::*[1]").takeIf { it.isVisible }
    }

    fun modelBadgeIsPurple(name: String): Boolean {
        val label = resultLabel(name)
        return label.isVisible && colorOf(label, "background-color").matches("#FAF5FF") &&
            colorOf(label, "color").matches("#8200DB") && colorOf(label, "border-top-color").matches("#E9D4FF")
    }

    fun summaryItem(label: String): String? = summaryValue(label)?.innerText()?.trim()
    fun summaryReadOnly(): Boolean = wizard().locator("input:visible, select:visible, textarea:visible").all()
        .all { it.isDisabled || it.getAttribute("readonly") != null }

    private fun footer(name: Pattern) = wizard().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(name))
    private fun resultLabel(label: String) = wizard().getByText(label, Locator.GetByTextOptions().setExact(true)).first()
    private fun modelCard(label: String) = wizard().locator("label:has(input[type=checkbox]), button[role=checkbox]")
        .filter(Locator.FilterOptions().setHas(page.getByText(label, Page.GetByTextOptions().setExact(true))))
        .or(wizard().locator("button[role=checkbox]").and(page.getByText(label, Page.GetByTextOptions().setExact(true))))
    private fun checkbox(card: Locator) = card.locator("input[type=checkbox]").or(card.and(wizard().locator("[role=checkbox]")))
    private fun wizardTitle(): Locator {
        val panel = wizard()
        val heading = panel.getByRole(AriaRole.HEADING).first()
        return if (heading.isVisible) heading else panel.locator("*").and(knownWizardTitle()).first()
    }

    fun next() = footer(NEXT).click()

    fun hasAiStep(): Boolean = wizard().getByText(AI_STEP).filter(Locator.FilterOptions().setVisible(true)).first().isVisible

    fun showsReview(id: String, name: String): Boolean =
        wizard().getByText(id, Locator.GetByTextOptions().setExact(true)).isVisible &&
            wizard().getByText(name, Locator.GetByTextOptions().setExact(true)).isVisible

    fun submit(actionLabel: String? = null): Boolean {
        val action = Locator.GetByRoleOptions().apply {
            if (actionLabel == null) setName(SAVE) else setName(actionLabel).setExact(true)
        }
        val response = page.waitForResponse(
            { it.request().method() == "POST" && NetworkRecorder.pathOf(it.url()) == CAMERA_API },
            { wizard().getByRole(AriaRole.BUTTON, action).click() },
        )
        return response.ok()
    }

    fun cameraStatus(id: String): String? {
        val camera = row(id)
        if (!camera.isVisible) return null
        return camera.getByRole(AriaRole.CELL, Locator.GetByRoleOptions().setName(STATUS)).allInnerTexts().singleOrNull()
    }

    fun deleteCreatedCamera(id: String) {
        if (isOpen()) cancel()
        row(id).getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(DELETE)).click()
        val confirm = button(DELETE_CONFIRM)
        if (confirm.isVisible) confirm.click()
    }

    fun containsCamera(id: String): Boolean = row(id).isVisible

    private fun row(id: String): Locator = page.getByRole(AriaRole.ROW).filter(
        Locator.FilterOptions().setHas(page.getByText(id, Page.GetByTextOptions().setExact(true))),
    )

    private fun field(label: Pattern): Locator =
        wizard().locator("label").filter(Locator.FilterOptions().setHasText(label))
            .locator("xpath=parent::*").locator("input, select, textarea")

    private fun wizard(): Locator {
        val knownTitle = knownWizardTitle()
        val info = page.getByText(Step.INFO.title, Page.GetByTextOptions().setExact(true))
        val dialog = page.getByRole(AriaRole.DIALOG).filter(Locator.FilterOptions().setHas(info.or(knownTitle)))
        return if (dialog.isVisible) dialog else knownTitle.locator("xpath=ancestor::div[.//button[normalize-space()='Cancel']][1]")
    }

    private fun knownWizardTitle(): Locator {
        val addTitle = page.getByText(TITLE, Page.GetByTextOptions().setExact(true))
        val editTitle = EnvConfig.optional("SF_CAM_EN_EDIT_TITLE") ?: return addTitle
        return addTitle.or(page.getByText(editTitle, Page.GetByTextOptions().setExact(true)))
    }

    private fun button(name: Pattern): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(name))

    companion object {
        private const val CAMERA_API = "/api/cameras"
        private val STEP_LABELS = Pattern.compile(Step.entries.joinToString("|", "^(?:", ")$") { TextMatch.escape(it.title) })
        private const val STEP_TICK = "svg.lucide-check"
        private val CLOSE = Pattern.compile("^(Close|X)$", Pattern.CASE_INSENSITIVE)
        private val AUTH_TYPE = Pattern.compile("^Authentications? Type", Pattern.CASE_INSENSITIVE)
        private val CHECK_AUTH = Pattern.compile("^Test Authentications?$", Pattern.CASE_INSENSITIVE)
        private val CHECK_STREAM = Pattern.compile("^Test Stream$", Pattern.CASE_INSENSITIVE)
        private val MAIN_STREAM = Pattern.compile("^Main Stream URL", Pattern.CASE_INSENSITIVE)
        private val CONFIRM = Pattern.compile("^(Add Camera & Deploy to Edge|Save Changes)$", Pattern.CASE_INSENSITIVE)
        private const val TITLE = "Add New Camera"
        private val ADD = Pattern.compile("^Add Camera$")
        private val NEXT = Pattern.compile("^Next Step$")
        private val CANCEL = Pattern.compile("^Cancel$")
        private val SAVE = Pattern.compile("^(Add Camera|Confirm|Save Camera|Create Camera|Add Camera & Deploy to Edge)$")
        private val DELETE = Pattern.compile("^Delete Camera$", Pattern.CASE_INSENSITIVE)
        private val DELETE_CONFIRM = Pattern.compile("^(Delete|Confirm Delete)$")
        private val STATUS = Pattern.compile("^(Online|Offline)$", Pattern.CASE_INSENSITIVE)
        private val AI_STEP = Pattern.compile("^(AI Models|AI Model Selection|Select AI Models)$")
        private val NAME = Pattern.compile("^Camera Name", Pattern.CASE_INSENSITIVE)
        private val PROTOCOL = Pattern.compile("^Protocol")
        private val ID = Pattern.compile("^Camera ID")
        private val ZONE = Pattern.compile("^Zone")
        private val VENDOR = Pattern.compile("^Vendor")
        private val IP = Pattern.compile("^(IP Address|Camera IP)")
        private val PORT = Pattern.compile("^(Port|RTSP Port)")
        private val USER = Pattern.compile("^(Username|Camera Username)")
        private val PASSWORD = Pattern.compile("^(Password|Camera Password)")
    }
}
