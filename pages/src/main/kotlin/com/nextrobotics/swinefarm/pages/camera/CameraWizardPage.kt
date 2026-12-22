package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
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
    ) {
        override fun toString(): String = "CameraFixture"
    }

    fun open() = button(ADD).click()

    fun isOpen(): Boolean = title().isVisible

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
    fun infoVisible(): Boolean = field(ID).isVisible && field(NAME).isVisible
    fun connectionsVisible(): Boolean = field(PROTOCOL).isVisible && field(IP).isVisible
    fun validationVisible(text: String): Boolean = wizard().getByText(text, Locator.GetByTextOptions().setExact(true)).isVisible
    fun idBorder() = colorOf(field(ID), "border-top-color")
    fun nameBorder() = colorOf(field(NAME), "border-top-color")
    fun completedStepColor() = colorOf(wizard().locator("svg[class*='lucide-check']").first(), "color")
    fun footerButtons(): List<String> = wizard().locator("button:visible").allInnerTexts().map(String::trim).filter(String::isNotEmpty)
    fun nextColor() = colorOf(button(NEXT), "background-color")
    fun previous(label: String) = wizard().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true)).click()
    fun cancel() = button(CANCEL).click()
    fun ipValue(): String = field(IP).inputValue()
    fun portValue(): String = field(PORT).inputValue()
    fun enterIp(value: String) = field(IP).fill(value)
    fun enterPort(value: String) = field(PORT).fill(value)
    fun ipErrorVisible(text: String): Boolean = field(IP).locator("..").getByText(text).isVisible
    fun protocols(): List<String> = field(PROTOCOL).locator("option").allInnerTexts().map(String::trim)
    fun protocol(): String = field(PROTOCOL).locator("option:checked").innerText().trim()
    fun selectProtocol(label: String) = field(PROTOCOL).selectOption(SelectOption().setLabel(label))
    fun connectionLabels(): List<String> = wizard().locator("label:visible").allInnerTexts().map(String::trim)
    private fun named(label: String) = field(Pattern.compile("^" + Pattern.quote(label) + "$"))
    fun placeholder(label: String): String? = named(label).getAttribute("placeholder")
    fun visibleField(label: String): Boolean = named(label).isVisible
    fun enterField(label: String, value: String) = named(label).fill(value)
    fun typeChannel(label: String, value: String): String {
        val input = named(label)
        input.pressSequentially(value)
        return input.inputValue()
    }

    fun fillConnection(fixture: CameraFixture) {
        field(IP).fill(fixture.ip)
        field(PORT).fill(fixture.port)
    }

    fun fillAuthentication(fixture: CameraFixture) {
        try {
            field(USER).fill(fixture.username)
            field(PASSWORD).fill(fixture.password)
        } catch (_: PlaywrightException) {
            throw IllegalStateException("Không điền được thông tin xác thực camera")
        }
    }

    fun next() = button(NEXT).click()

    fun hasAiStep(): Boolean = wizard().getByText(AI_STEP).filter(Locator.FilterOptions().setVisible(true)).count() > 0

    fun showsReview(id: String, name: String): Boolean =
        wizard().getByText(id, Locator.GetByTextOptions().setExact(true)).isVisible &&
            wizard().getByText(name, Locator.GetByTextOptions().setExact(true)).isVisible

    fun submit(): Boolean {
        val response = page.waitForResponse(
            { it.request().method() == "POST" && NetworkRecorder.pathOf(it.url()) == CAMERA_API },
            { wizard().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(SAVE)).click() },
        )
        return response.ok()
    }

    fun cameraStatus(id: String): String? {
        val camera = row(id)
        if (!camera.isVisible) return null
        return camera.getByRole(AriaRole.CELL, Locator.GetByRoleOptions().setName(STATUS)).allInnerTexts().singleOrNull()
    }

    fun deleteCreatedCamera(id: String) {
        if (isOpen()) button(CANCEL).click()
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
            .locator("xpath=parent::*").locator("input,select")

    private fun wizard(): Locator {
        val dialog = page.getByRole(AriaRole.DIALOG)
        return if (dialog.isVisible) dialog else title().locator("xpath=ancestor::div[.//button[normalize-space()='Cancel']][1]")
    }

    private fun title(): Locator = page.getByText(TITLE, Page.GetByTextOptions().setExact(true))

    private fun button(name: Pattern): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(name))

    companion object {
        private const val CAMERA_API = "/api/cameras"
        private const val TITLE = "Add New Camera"
        private val ADD = Pattern.compile("^Add Camera$")
        private val NEXT = Pattern.compile("^Next Step$")
        private val CANCEL = Pattern.compile("^Cancel$")
        private val SAVE = Pattern.compile("^(Add Camera|Confirm|Save Camera|Create Camera)$")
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
