package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.tests.support.AlarmLog
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.answer

/** Câu trả lời của người trực cổng: cổng vật lý có tự mở không. Ghi có hoặc không, để cổng tự mở khác với không ai trả lời. */
internal object GateReport {
    private const val QUESTION = "cong-tu-mo"
    private const val YES = "co"
    private const val NO = "khong"

    /** Hướng dẫn gửi kèm tệp ready cho người trực cổng. */
    val NOTE = listOf(
        "Xe vừa đạt đủ các bước, web đã báo Entry APPROVED. Cổng vật lý có tự mở không? Người trực bấm mở thì không tính là tự mở.",
        "Ghi tệp confirmed đúng 1 dòng: $QUESTION = $YES hoặc $QUESTION = $NO, viết có dấu cũng được.",
    )

    /** true khi cổng tự mở, null khi chưa có câu trả lời dùng được. Tệp có nội dung mà sai dạng thì gửi nội dung cho [rejected]. */
    fun read(request: InstallationCheckpoints.Request, rejected: (String) -> Unit = {}): Boolean? = request.answer(rejected, ::parse)

    fun parse(text: String): Boolean? {
        val line = text.removePrefix("\uFEFF").lines().map(String::trim).filter(String::isNotEmpty).singleOrNull() ?: return null
        if ('=' !in line || AlarmLog.plain(line.substringBefore('=')) != QUESTION) return null
        return when (AlarmLog.plain(line.substringAfter('='))) {
            YES -> true
            NO -> false
            else -> null
        }
    }
}
