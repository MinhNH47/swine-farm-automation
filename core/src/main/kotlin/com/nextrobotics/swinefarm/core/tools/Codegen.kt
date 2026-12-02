package com.nextrobotics.swinefarm.core.tools

import com.microsoft.playwright.CLI
import com.nextrobotics.swinefarm.core.config.EnvConfig

/** Mở Playwright codegen tại `SF_URL` để ghi thao tác thành code, tra locator: `gradlew.bat :tests:codegen`. */
fun main() {
    CLI.main(arrayOf("codegen", EnvConfig.baseUrl))
}
