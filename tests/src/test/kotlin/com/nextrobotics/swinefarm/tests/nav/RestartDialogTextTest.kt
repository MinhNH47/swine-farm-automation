package com.nextrobotics.swinefarm.tests.nav

import com.nextrobotics.swinefarm.tests.nav.NavigationConfirmationTest.Companion.isConsequence
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Chữ tự đặt, không mở web. Nhãn trong hộp khởi động lại không được tính là câu nêu hậu quả. */
class RestartDialogTextTest {

    @Test
    fun labelsAreNotAConsequence() {
        val labels = listOf("Khởi động lại Tuân thủ PPE?", "Khởi động lại", "Huỷ", "TÁC ĐỘNG", "Đang chạy", "DỊCH VỤ AI")
        val shown = labels + listOf("Tác động:", "đang chạy", "Để xác nhận, gõ ai_ppe vào ô bên dưới", "ai_ppe · 1.0", "Cảnh báo")
        assertEquals(emptyList<String>(), shown.filter { isConsequence(it, "ai_ppe", labels) })
        assertEquals(listOf(SENTENCE), (shown + SENTENCE).filter { isConsequence(it, "ai_ppe", labels) })
    }

    private companion object {
        const val SENTENCE = "Camera sẽ ngừng phân tích trong lúc dịch vụ khởi động."
    }
}
