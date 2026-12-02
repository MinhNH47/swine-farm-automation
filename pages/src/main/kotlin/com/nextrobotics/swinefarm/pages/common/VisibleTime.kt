package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator

data class RenderedEventTime(val lines: List<String>, val rightOfLabel: Boolean)

internal fun Locator.visibleLines(): List<String> =
    if (isVisible) innerText().lineSequence().map(String::trim).filter(String::isNotEmpty).toList() else emptyList()

/** Tìm hai dòng thời gian liên tiếp trong cùng mục với nhãn sự kiện. */
internal fun readEventTime(label: Locator): RenderedEventTime? {
    if (!label.isVisible) return null
    val raw = label.evaluate(
        """el => {
            const date = /^(?:\d{1,2}[/-]\d{1,2}[/-]\d{4}|\d{4}[/-]\d{1,2}[/-]\d{1,2})$/;
            const time = /^\d{1,2}:\d{1,2}(?::\d{1,2})?(?:\s+[AP]M)?$/i;
            const boxForLine = (root, line) => {
                const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
                for (let text=walker.nextNode(); text; text=walker.nextNode()) {
                    const match = [...text.data.matchAll(/[^\r\n]+/g)].find(m=>m[0].trim()===line);
                    if (!match) continue;
                    const range=document.createRange();
                    const start=match.index+match[0].indexOf(line);
                    range.setStart(text,start);
                    range.setEnd(text,start+line.length);
                    const b=range.getBoundingClientRect();
                    if (b.width>0 && b.height>0) return b;
                }
                return null;
            };
            for (let row=el.parentElement, depth=0; row && depth<4; row=row.parentElement, depth++) {
                const lines=row.innerText.split(/\r?\n/).map(s=>s.trim()).filter(Boolean);
                const dates=lines.map((line,index)=>date.test(line)?index:-1).filter(index=>index>=0);
                if (dates.length>1) return null;
                const i=dates[0];
                if (i===undefined || !time.test(lines[i+1]||"")) continue;
                const labelBox=el.getBoundingClientRect();
                const dateBox=boxForLine(row,lines[i]), timeBox=boxForLine(row,lines[i+1]);
                const rightOfLabel=!!dateBox && !!timeBox && labelBox.width>0
                    && Math.min(dateBox.left,timeBox.left)>=labelBox.right-1
                    && dateBox.top<=labelBox.bottom+1 && timeBox.bottom>=labelBox.top-1;
                return {lines:lines.slice(i,i+2), rightOfLabel};
            }
            return null;
        }""",
    ) as? Map<*, *> ?: return null
    val lines = (raw["lines"] as? List<*>)?.filterIsInstance<String>() ?: return null
    return RenderedEventTime(lines, raw["rightOfLabel"] == true)
}
