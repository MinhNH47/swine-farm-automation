package com.nextrobotics.swinefarm.pages.ppe

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.pages.common.CompactLogPage

/** Tab Access Log của PPE. Tên cột đọc theo chữ hoa vì CSS có thể đổi hoa thường (PB-072). */
class PpeLogPage(tab: Page? = null) : CompactLogPage(tab) {

    /** Cột cuối chứa icon mắt; TC giao dev chốt tên cột này. */
    override val evidenceColumn: String get() = headers().last()

    override fun headers(): List<String> = super.headers().map(String::uppercase)

    companion object {
        const val TIME = "TIME"
        const val CAMERA = "CAMERA"
        const val STATUS = "PPE STATUS"
        const val MISSING = "MISSING ITEM"
    }
}
