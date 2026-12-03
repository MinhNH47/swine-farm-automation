package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator

/** Giá trị hiển thị trong cùng box với nhãn, kể cả gạch ngang khi rỗng. */
internal fun readMetricValue(label: Locator): String? =
    if (!label.isVisible) null else label.evaluate(
        """e => {
            for (let p = e.parentElement, i = 0; p && i < 3; p = p.parentElement, i++) {
                const value = p.innerText.split(/\n/).map(s => s.trim()).find(s => /^(?:—|\d[\d,.%]*(?:\s*\/\s*\d[\d,.]*)?)$/.test(s));
                if (value) return value;
            }
            return null;
        }""",
    ) as String?
