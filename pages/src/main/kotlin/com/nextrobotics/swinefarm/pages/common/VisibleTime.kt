package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator

internal fun Locator.visibleLines(): List<String> =
    if (isVisible) innerText().lineSequence().map(String::trim).filter(String::isNotEmpty).toList() else emptyList()

/** Tìm hai dòng thời gian liên tiếp trong cùng mục với nhãn sự kiện. */
internal fun timeLinesNear(label: Locator): List<String> {
    if (!label.isVisible) return emptyList()
    @Suppress("UNCHECKED_CAST")
    return label.evaluate(
        """el => {
            const date = /^(?:\d{1,2}[/-]\d{1,2}[/-]\d{4}|\d{4}[/-]\d{1,2}[/-]\d{1,2})$/;
            const time = /^\d{1,2}:\d{1,2}(?::\d{1,2})?(?:\s+[AP]M)?$/i;
            for (let row=el.parentElement, depth=0; row && depth<4; row=row.parentElement, depth++) {
                const lines=row.innerText.split(/\r?\n/).map(s=>s.trim()).filter(Boolean);
                const dates=lines.map((line,index)=>date.test(line)?index:-1).filter(index=>index>=0);
                if (dates.length>1) return [];
                const i=dates[0];
                if (i!==undefined && time.test(lines[i+1]||"")) return lines.slice(i,i+2);
            }
            return [];
        }""",
    ) as List<String>
}
