package com.nextrobotics.swinefarm.tests.lang

import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage

/** [findings] là lỗi thấy trên web, [unchecked] là phần chưa rà được. */
internal data class EdgeTabReport(val findings: List<String>, val unchecked: List<String>)

/**
 * Mở từng tab của Thiết bị Edge rồi gọi [inspect] với tên tab đang hiện.
 * Dải tab đã hiện mà tên khác sheet là lỗi. Tab sai ngôn ngữ vẫn được mở để rà nội dung.
 */
internal fun inspectEdgeTabs(edge: EdgeDevicesPage, vi: Boolean, timeoutMs: Number, inspect: (String) -> Unit): EdgeTabReport {
    if (!edge.waitUntil(timeoutMs) { edge.tabLabels().isNotEmpty() }) {
        return EdgeTabReport(emptyList(), listOf("không thấy dải tab"))
    }
    val shown = edge.tabLabels()
    val expected = EdgeDevicesPage.Tab.entries.map { if (vi) it.vi else it.en }
    val findings = mutableListOf<String>()
    val unchecked = mutableListOf<String>()
    if (shown.sorted() != expected.sorted()) findings += "hiện các tab $shown, sheet ghi $expected"
    for (tab in EdgeDevicesPage.Tab.entries) {
        val label = shown.firstOrNull { it == tab.vi || it == tab.en } ?: continue
        edge.select(tab)
        if (!edge.waitForTab(tab, timeoutMs)) {
            unchecked += "không mở được tab $label"
            continue
        }
        inspect(label)
        edge.titleInOtherLanguage(tab, vi)?.let { findings += "/ $label còn tiêu đề \"$it\" sai ngôn ngữ" }
    }
    return EdgeTabReport(findings, unchecked)
}
