package com.nextrobotics.swinefarm.tests.uxui

import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage.MenuItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

/** EN chưa chốt nhãn. Đối chiếu link với mục VI đã xác định bằng tên, không lấy mục dư làm chuẩn. */
internal fun assertSidebarMenu(items: List<MenuItem>, step: String, evaluationPath: String? = null): MenuItem {
    val names = items.map { it.name }
    assertEquals(13, items.size, "$step: tổng số mục $names")
    val vietnamese = evaluationPath == null
    val matches = items.filter {
        if (vietnamese) it.name == NavBarPage.EVALUATION_VI else it.path == evaluationPath
    }
    assertEquals(1, matches.size, "$step: cần đúng một mục Đánh giá hệ thống trong $names")
    val evaluation = matches.single()
    assertTrue(evaluation.path.startsWith("/") && items.count { it.path == evaluation.path } == 1,
        "$step: Đánh giá hệ thống cần đường dẫn riêng")
    assertTrue(evaluation.name.isNotBlank() && names.count { it == evaluation.name } == 1 &&
        forbiddenLabels.none { it.equals(evaluation.name, ignoreCase = true) } &&
        (vietnamese || evaluation.name != NavBarPage.EVALUATION_VI),
        "$step: nhãn Đánh giá hệ thống không hợp lệ trong $names")
    assertEquals(if (vietnamese) NavBarPage.MENU_VI else NavBarPage.MENU_EN,
        names - evaluation.name, "$step: thứ tự 7 mục chính và 5 ứng dụng")
    return evaluation
}

private val forbiddenLabels = setOf(
    "Restricted Zone", "Khu vực hạn chế", "AI Model Library", "Thư viện mô hình AI",
)
