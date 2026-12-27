package com.nextrobotics.swinefarm.tests.support

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Companion.GROUPS_EN
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Đổi và trả quyền nhóm trên trang tự viết: máy chủ là biến `server` trong trang, không mở web, không gọi API. */
class PermissionEditorOfflineTest {

    /** Phiên giả: phiên trả quyền dùng chung tab với phiên chính. [vietnamese] là phiên trả quyền hiện ngôn ngữ khác. */
    private class Farm(val page: Page, private val vietnamese: Boolean = false) : PermissionSession {
        val view = PermissionGroupsPage(page)
        val restores = mutableListOf<() -> Unit>()
        var readable = true
        val baseline = server()
        val editor = PermissionEditor(view, baseline, KEYS, { NAMES }, this)

        fun server(): Map<String, Map<String, String>> = (page.evaluate("() => server") as Map<*, *>).entries.associate { (group, cells) ->
            group.toString() to (cells as Map<*, *>).entries.associate { (key, value) -> key.toString() to value.toString() }
        }

        override fun read() = if (readable) server() else null

        override fun onTeardown(name: String, action: () -> Unit) {
            restores += action
        }

        override fun restorePage(): BasePage = view

        override fun openRestoreGroups(): PermissionGroupsPage {
            page.evaluate("vietnamese => { closeBox(); names = vietnamese ? ['Máy quay', 'Sự kiện'] : names; render() }", vietnamese)
            return view
        }

        fun turnOff(permission: Permission) {
            editor.open(PIGPRO, 2)
            editor.set(permission, false, 2)
            editor.save(2)
        }

        /** Request sửa quyền Operator mất phản hồi. [write] là việc máy chủ làm với request đó. */
        fun loseEdit(write: String) {
            assertThrows(IllegalStateException::class.java) {
                editor.sendRefusedEdit(OPERATOR, undo = { page.evaluate("() => { server.Operator.events = 'false' }") }) {
                    page.evaluate("() => { $write }")
                    throw IllegalStateException("mất kết nối")
                }
            }
        }

        fun restore() = restores.single()()
    }

    @Test
    fun restoreIsRegisteredBeforeTheFirstToggleAndBringsEveryCellBack() = farm { farm ->
        farm.editor.open(PIGPRO, 1)
        assertAll({ assertEquals(1, farm.restores.size) }, { assertEquals(farm.baseline, farm.server()) })
        farm.editor.set(Permission.CAMERAS_AND_AI, false, 2)
        farm.editor.save(2)
        assertEquals("false", farm.server().getValue("Pigpro")["cameras"])
        farm.restore()
        assertAll({ assertEquals(farm.baseline, farm.server()) }, { assertTrue(farm.editor.isBackToBaseline()) })
    }

    /** Ca dừng khi hộp còn mở với công tắc đã gạt nhưng chưa lưu, sau một lần lưu trước đó. */
    @Test
    fun restoreWorksWhenTheCaseStopsInsideTheDialog() = farm { farm ->
        farm.turnOff(Permission.CAMERAS_AND_AI)
        farm.editor.open(PIGPRO, 3)
        farm.editor.set(Permission.HANDLE_EVENTS, false, 3)
        farm.restore()
        assertEquals(farm.baseline, farm.server())
    }

    /** Hộp đóng trước khi máy chủ ghi xong: đọc ngay thì thấy quyền còn đúng, rồi lần ghi đến muộn làm lệch. */
    @Test
    fun restoreWaitsForTheLastSaveToLand() = farm { farm ->
        farm.page.evaluate("() => { saveDelay = 700 }")
        farm.turnOff(Permission.CAMERAS_AND_AI)
        farm.page.evaluate("() => { saveDelay = 0 }")
        farm.restore()
        farm.page.waitForTimeout(1_000.0)
        assertEquals(farm.baseline, farm.server())
    }

    /** Lần lưu chưa ghi thì quyền đọc được vẫn đúng, nên phải báo tên nhóm: nó có thể được ghi sau khi ca kết thúc. */
    @Test
    fun saveThatHasNotLandedInTimeIsReported() = farm { farm ->
        farm.page.evaluate("() => { saveDelay = 600000 }")
        farm.turnOff(Permission.CAMERAS_AND_AI)
        val error = assertThrows(AssertionError::class.java) { farm.restore() }
        assertAll({ assertEquals(farm.baseline, farm.server()) }, { assertTrue("$LATE_WRITE Pigpro" in error.stackTraceToString()) })
    }

    @Test
    fun editRequestWithoutAnAnswerIsUndoneWhenItLands() = farm { farm ->
        farm.loseEdit("setTimeout(() => { server.Operator.events = 'true' }, 700)")
        farm.restore()
        farm.page.waitForTimeout(1_000.0)
        assertEquals(farm.baseline, farm.server())
    }

    @Test
    fun editRequestThatNeverLandsIsReported() = farm { farm ->
        farm.loseEdit("")
        val error = assertThrows(AssertionError::class.java) { farm.restore() }
        assertTrue("$LATE_WRITE Operator" in error.stackTraceToString())
    }

    @Test
    fun refusedEditRequestIsNotUndone() = farm { farm ->
        var undone = 0
        assertEquals(403, farm.editor.sendRefusedEdit(OPERATOR, undo = { undone++ }) { 403 })
        assertDoesNotThrow { farm.restore() }
        assertEquals(0, undone)
    }

    @Test
    fun changeToAnotherGroupIsReportedCellByCell() = farm { farm ->
        farm.page.evaluate("() => { sideEffect = () => { server['Farm Manager'].events = 'false' } }")
        farm.turnOff(Permission.CAMERAS_AND_AI)
        val error = assertThrows(AssertionError::class.java) { farm.restore() }
        assertAll(
            { assertTrue("Farm Manager / events: đang false, cần true" in error.stackTraceToString()) },
            { assertEquals("true", farm.server().getValue("Pigpro")["cameras"], "nhóm mà ca đã đổi vẫn được trả") },
        )
    }

    @Test
    fun unreadableApiIsNotTakenForRestored() = farm { farm ->
        farm.turnOff(Permission.CAMERAS_AND_AI)
        farm.readable = false
        val error = assertThrows(AssertionError::class.java) { farm.restore() }
        assertTrue("không đọc được API" in error.stackTraceToString())
    }

    /** Phiên trả quyền hiện tên quyền ở ngôn ngữ khác nên công tắc, mức quản lý được tìm theo vị trí. */
    @Test
    fun switchesAndAccountLevelAreRestoredByPosition() = farm(vietnamese = true) { farm ->
        farm.editor.open(PIGPRO, 1)
        farm.editor.set(Permission.HANDLE_EVENTS, false, 2)
        farm.editor.chooseLevel(0, "none", 2)
        farm.editor.save(2)
        assertEquals(mapOf("cameras" to "true", "events" to "false", "accounts" to "none"), farm.server()["Pigpro"])
        farm.restore()
        assertEquals(farm.baseline, farm.server())
    }

    @Test
    fun onlyTheIntendedCellMayChangeOnThePage() = farm { farm ->
        val before = farm.editor.matrix()
        farm.turnOff(Permission.CAMERAS_AND_AI)
        fun check(allowed: Boolean) = farm.editor.assertOnlyChanged(before, PIGPRO, Permission.CAMERAS_AND_AI, allowed, 2)
        assertAll(
            { assertDoesNotThrow { check(allowed = false) } },
            { assertThrows(AssertionError::class.java) { check(allowed = true) } },
        )
        farm.page.evaluate("() => { server['Operator'].events = 'true'; render() }")
        assertThrows(AssertionError::class.java) { check(allowed = false) }
    }

    @Test
    fun requestIsNotSentWhileTheApiStillGrantsThePermission() = farm { farm ->
        fun check() = farm.editor.assertApplied(PIGPRO, Permission.CAMERAS_AND_AI, "false", farm.server(), 4)
        assertThrows(AssertionError::class.java) { check() }
        farm.turnOff(Permission.CAMERAS_AND_AI)
        assertAll(
            { assertDoesNotThrow { check() } },
            { assertThrows(AssertionError::class.java) { farm.editor.assertApplied(PIGPRO, Permission.CAMERAS_AND_AI, "false", emptyMap(), 4) } },
        )
    }

    private fun farm(vietnamese: Boolean = false, check: (Farm) -> Unit) = withMarkup(PAGE) { page ->
        page.setDefaultTimeout(5_000.0)
        check(Farm(page, vietnamese))
    }

    private companion object {
        val PIGPRO = GROUPS_EN.indexOf("Pigpro")
        val OPERATOR = GROUPS_EN.indexOf("Operator")
        const val LATE_WRITE = "chưa thấy API ghi xong lần sửa quyền cuối của"
        val KEYS = mapOf(Permission.CAMERAS_AND_AI to "cameras", Permission.HANDLE_EVENTS to "events", Permission.ACCOUNTS to "accounts")
        val NAMES = mapOf(Permission.CAMERAS_AND_AI to "Cameras", Permission.HANDLE_EVENTS to "Events", Permission.ACCOUNTS to "Accounts")

        const val PAGE = """<section><div><p><svg class="lucide-shield" width="9" height="9"></svg></p><div id="cards"></div></div>
            <div><table><tbody id="rows"></tbody></table></div></section><div id="box"></div>
            <script>
            const groups = ['System Admin', 'Farm Manager', 'Pigpro', 'Operator'];
            const levels = ['none', 'lower'];
            const server = {
                'System Admin': { cameras: 'true', events: 'true', accounts: 'lower' },
                'Farm Manager': { cameras: 'true', events: 'true', accounts: 'lower' },
                'Pigpro': { cameras: 'true', events: 'true', accounts: 'lower' },
                'Operator': { cameras: 'false', events: 'false', accounts: 'none' },
            };
            let names = ['Cameras', 'Events'], saveDelay = 0, sideEffect = () => {};
            const icon = on => '<svg class="' + (on ? 'lucide-circle-check-big' : 'lucide-circle-x') + '" width="9" height="9"></svg>';
            function render() {
                cards.innerHTML = groups.map((name, index) => '<div><div><span>' + name + '</span></div><div><button onclick="openBox(' + index + ')">Edit</button></div></div>').join('');
                rows.innerHTML = ['cameras', 'events'].map((key, row) => '<tr><td><div>' + names[row] + '</div></td>'
                    + groups.map(name => '<td>' + icon(server[name][key] === 'true') + '</td>').join('') + '</tr>').join('');
            }
            function openBox(index) {
                const own = server[groups[index]];
                box.innerHTML = '<div role="dialog" aria-modal="true"><h2>Edit - ' + groups[index] + '</h2>'
                    + ['cameras', 'events'].map((key, row) => '<div><p>' + names[row] + '</p><button role="switch" data-key="' + key + '" aria-checked="' + own[key]
                        + '" onclick="this.setAttribute(\'aria-checked\', this.getAttribute(\'aria-checked\') !== \'true\')"><span>o</span></button></div>').join('')
                    + '<div role="radiogroup">' + levels.map(level => '<label><input type="radio" name="level" value="' + level + '"' + (own.accounts === level ? ' checked' : '') + '>' + level + '</label>').join('') + '</div>'
                    + '<div><button onclick="closeBox()">Cancel</button><button onclick="saveBox(' + index + ')">Save</button></div></div>';
            }
            function closeBox() { box.innerHTML = '' }
            function saveBox(index) {
                const next = { accounts: box.querySelector('input:checked').value };
                box.querySelectorAll('[role=switch]').forEach(item => { next[item.dataset.key] = item.getAttribute('aria-checked') });
                const apply = () => { Object.assign(server[groups[index]], next); sideEffect(); render() };
                closeBox();
                if (saveDelay) setTimeout(apply, saveDelay); else apply();
            }
            render();
            </script>"""
    }
}
