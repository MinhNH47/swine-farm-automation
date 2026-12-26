package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage

/** Synthetic documents only. No application session, recording, credentials or network. */
internal fun withPigMarkup(html: String, check: (PigCountingPage, PigCountingHistoryPage) -> Unit) =
    withMarkup(html) { page -> check(PigCountingPage(page), PigCountingHistoryPage(page)) }
