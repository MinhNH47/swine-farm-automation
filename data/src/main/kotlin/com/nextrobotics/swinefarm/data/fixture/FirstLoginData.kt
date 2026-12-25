package com.nextrobotics.swinefarm.data.fixture

/** Tài khoản thử của TCLOG_033, theo cột Data input. */
object FirstLoginData {
    const val INITIAL_PASSWORD = "Test@1234"

    fun usernameFor(runId: String): String = "tcfirst$runId@cpf.co.th"
}
