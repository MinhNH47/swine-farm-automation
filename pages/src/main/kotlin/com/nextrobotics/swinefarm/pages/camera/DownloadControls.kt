package com.nextrobotics.swinefarm.pages.camera

import com.nextrobotics.swinefarm.pages.common.DomProbe

/** Điều khiển đang hiện trên Camera Playback: [found] là nút tải clip, [unsure] là nút không biết dùng làm gì. Mỗi dòng mô tả một nút. */
data class DownloadControls(val found: List<String>, val unsure: List<String>) {

    internal companion object {
        /**
         * Trong khung phát, nút nào nằm ngoài các icon ở tham số và nút tốc độ đều là nút thừa. Ngoài khung phát có nhiều nút khác,
         * nên chỉ lấy nút mang dấu hiệu tải, lưu, xuất hoặc nút không có tên và không nhận ra được icon.
         */
        const val FIND = """(root, icons) => {
            ${DomProbe.VISIBLE_FN}
            const ACTION = 'button, a, select, summary, [role=button], [role=link], [role^=menuitem], [role=switch], [role=checkbox], [role=combobox], ' +
                'input:not([type=range], [type=hidden])';
            const KEEP = 'video, input[type=range], [role=slider]';
            const SKIP = '.rdp, select, [data-slot=tooltip-trigger] > button[aria-label]';
            const ICON = /download|file-down|folder-down|cloud-down|arrow-down-to-(?:line|bracket|dot)/i;
            const word = text => new RegExp('(^|[^\\p{L}])(?:' + text + ')([^\\p{L}]|$)', 'iu');
            const NAME = [word('downloads?'), word('(?:save|export)[^\\p{L}]+(?:.*[^\\p{L}])?(?:clip|video|segment|footage|file)s?'),
                word('tải[^\\p{L}]+(?:xuống|về|clip|video|đoạn|bản ghi|tệp|file)'), word('(?:lưu|xuất)[^\\p{L}]+(?:clip|video|đoạn|tệp|file)')];
            const HINT = word('save|export|share|clip|lưu|xuất|chia sẻ|tải(?![^\\p{L}]+lại)');
            const SPEED = /^\d+(?:\.\d+)?×$/;
            const clean = text => (text || '').normalize('NFC').replace(/\s+/g, ' ').trim();
            const labels = e => [e.innerText, e.getAttribute('aria-label'), e.title, e.value, e.querySelector('svg title')?.textContent].map(clean).filter(Boolean);
            const name = e => labels(e).join(' ');
            const icon = e => [e, ...e.querySelectorAll('*')].filter(i => i.matches('svg, i, img, use')).map(i => [
                i.getAttribute('class'), (i.getAttribute('src') || '').split('/').pop(), i.getAttribute('href'), i.getAttribute('data-icon')].join(' ')).join(' ');
            const lucide = e => icon(e).split(/\s+/).filter(c => c.startsWith('lucide-'));
            const downloads = e => e.matches('[download]') || !!e.querySelector('[download]') || ICON.test(icon(e)) || NAME.some(n => n.test(name(e)));
            const describe = (e, place) => {
                const box = e.getBoundingClientRect(), at = Math.round(box.x) + ',' + Math.round(box.y);
                return place + ': ' + e.tagName.toLowerCase() + ' "' + name(e).slice(0, 40) + '", icon ' + (lucide(e).join(' ') || 'không rõ') + ', tại ' + at;
            };
            const actions = scope => {
                const all = [...scope.querySelectorAll(ACTION)];
                return all.filter(e => vis(e) && !all.some(other => other !== e && other.contains(e)));
            };
            const found = [], unsure = [];

            const player = [...root.querySelectorAll('div.overflow-hidden')].filter(e => e.querySelector('video')).pop();
            if (player) {
                const allowed = icons.map(i => 'lucide-' + i);
                const pointer = e => getComputedStyle(e).cursor === 'pointer';
                // Phần tử bấm được mà không dùng thẻ button; con trỏ được thừa kế nên chỉ lấy phần tử ngoài cùng.
                const clickable = [...player.querySelectorAll('*')].filter(e => vis(e) && pointer(e) && !pointer(e.parentElement) &&
                    !e.closest(ACTION + ',' + KEEP) && !e.querySelector(ACTION + ',' + KEEP));
                // Lớp trong suốt phủ gần hết khung video chỉ để bấm phát, tạm dừng.
                const screen = player.querySelector('video').getBoundingClientRect();
                const covers = e => {
                    const box = e.getBoundingClientRect();
                    const width = Math.min(box.right, screen.right) - Math.max(box.left, screen.left);
                    const height = Math.min(box.bottom, screen.bottom) - Math.max(box.top, screen.top);
                    return width >= screen.width * 0.9 && height >= screen.height * 0.9;
                };
                const overlay = e => !labels(e).length && !e.querySelector('svg, i, img, use, canvas') && covers(e);
                const controls = [...actions(player), ...clickable];
                controls.forEach(e => {
                    if (downloads(e)) found.push(describe(e, 'trong khung phát'));
                    else if (!overlay(e) && !labels(e).some(l => SPEED.test(l)) && !lucide(e).some(i => allowed.includes(i))) unsure.push(describe(e, 'trong khung phát'));
                });
                [...player.querySelectorAll('svg, i')].filter(e => vis(e) && ICON.test(icon(e)) && !controls.some(c => c.contains(e)))
                    .forEach(e => found.push(describe(e, 'trong khung phát')));
                player.querySelectorAll('video[controls]').forEach(e => {
                    if (vis(e) && !/nodownload/i.test(e.getAttribute('controlslist') || '')) unsure.push('trong khung phát: thanh điều khiển của trình duyệt có mục tải');
                });
            }

            const opened = [...document.querySelectorAll('[role=menu], [role=dialog]')].filter(e => !root.contains(e));
            [root, ...opened].flatMap(actions).filter(e => !player?.contains(e) && !e.closest(SKIP)).forEach(e => {
                if (downloads(e)) found.push(describe(e, 'ngoài khung phát'));
                else if (HINT.test(name(e)) || (!name(e) && !lucide(e).length)) unsure.push(describe(e, 'ngoài khung phát'));
            });
            return [found, unsure];
        }"""
    }
}
