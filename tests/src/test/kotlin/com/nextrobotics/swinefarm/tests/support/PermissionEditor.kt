package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Cell
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Companion.GROUPS_EN
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Tab
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.function.Executable

private const val OPEN_LIMIT = 10_000L
private const val RESTORE = "quyền 4 nhóm về mốc ban đầu"

/** Những gì việc trả quyền cần từ ca test. */
internal interface PermissionSession {
    /** Quyền 4 nhóm theo API; null khi chưa đọc được. */
    fun read(): Map<String, Map<String, String>>?

    /** Đăng ký [action] chạy khi ca kết thúc, kể cả khi ca lỗi. */
    fun onTeardown(name: String, action: () -> Unit)

    /** Trang ở phiên System Admin riêng, đã đăng nhập: trang của ca có thể đang dừng giữa hộp. */
    fun restorePage(): BasePage

    /** Mở tab nhóm quyền ở phiên riêng đó. */
    fun openRestoreGroups(): PermissionGroupsPage
}

/**
 * Đổi quyền nhóm trên [view] (tab nhóm quyền đang mở bằng System Admin) rồi trả về [baseline]. Quyền áp cho mọi tài khoản của nhóm
 * nên ca test chỉ lấy được lớp này qua `BlockerTest.permissionEditor`, sau khi đủ điều kiện ghi và 4 nhóm đang ở mặc định.
 * Việc trả quyền được đăng ký trước lần gạt đầu tiên và so lại mọi ô của 4 nhóm, kể cả nhóm mà ca không định đổi.
 */
internal class PermissionEditor(
    private val view: PermissionGroupsPage,
    private val baseline: Map<String, Map<String, String>>,
    private val keys: Map<Permission, String>,
    names: () -> Map<Permission, String>,
    private val session: PermissionSession,
) {
    /** Hộp của một nhóm trước khi test gạt, ghi theo vị trí vì phiên trả quyền có thể ở ngôn ngữ khác. [level] là -1 khi không mức nào được chọn. */
    private class Initial(val switches: List<Boolean>, val level: Int)

    /** Giá trị mà lần lưu gần nhất đang ghi. */
    private class Saved(val group: String, val cells: Map<String, String>)

    private val names by lazy(names)
    private val initial = linkedMapOf<Int, Initial>()
    private val changed = mutableMapOf<String, String>()
    private var opened = -1
    private var lastSaved: Saved? = null

    /** Tên dòng quyền và công tắc của [permission] trên giao diện. */
    fun nameOf(permission: Permission): String = names.getValue(permission)

    /** Mở hộp chỉnh sửa quyền của nhóm thứ [group]. */
    fun open(group: Int, step: Int) {
        // Phiên trả quyền không đăng nhập được thì dừng ở đây, trước khi quyền bị đổi.
        if (initial.isEmpty()) session.restorePage()
        openDialog(view, group, "Bước $step")
        if (initial.isEmpty()) session.onTeardown(RESTORE, ::restore)
        initial.getOrPut(group) { Initial(view.switches().map { it.on }, view.userChoices().indexOfFirst { it.selected }) }
        changed.clear()
        opened = group
    }

    fun assertSwitch(permission: Permission, on: Boolean, step: Int) =
        assertEquals(on, switchOn(nameOf(permission)), "Bước $step: trạng thái công tắc ${nameOf(permission)} khi mở hộp")

    /** Gạt công tắc của [permission] trong hộp đang mở sang [on], chưa lưu. */
    fun set(permission: Permission, on: Boolean, step: Int) {
        assertSwitch(permission, !on, step)
        val name = nameOf(permission)
        view.toggle(name)
        assertTrue(view.waitUntil { switchOn(name) == on }, "Bước $step: công tắc $name đổi sang ${if (on) "bật" else "tắt"}")
        write(permission, on.toString())
    }

    /** Chọn mức quản lý tài khoản thứ [index] trong hộp đang mở, chưa lưu. [apiValue] là giá trị API của mức này. */
    fun chooseLevel(index: Int, apiValue: String, step: Int) {
        view.pressUserChoice(index)
        assertTrue(view.waitUntil { view.userChoices().getOrNull(index)?.selected == true }, "Bước $step: mức quản lý tài khoản thứ ${index + 1} được chọn")
        write(Permission.ACCOUNTS, apiValue)
    }

    fun save(step: Int) {
        // Ghi trước khi bấm: ca dừng ngay sau lần bấm thì việc trả quyền vẫn biết phải chờ giá trị nào.
        lastSaved = Saved(GROUPS_EN[opened], changed.toMap())
        view.save()
        assertTrue(view.waitUntil(OPEN_LIMIT) { !view.dialogOpen() }, "Bước $step: hộp quyền đóng sau khi lưu")
    }

    fun matrix(): Map<String, List<Cell>> = view.permissionRows().associate { it.name to it.cells }

    /** So với [before], bảng quyền chỉ đổi ô [permission] của nhóm thứ [group] sang ✓ ([allowed]) hoặc ⊗. */
    fun assertOnlyChanged(before: Map<String, List<Cell>>, group: Int, permission: Permission, allowed: Boolean, step: Int) {
        val row = nameOf(permission)
        fun Map<String, List<Cell>>.others() = mapValues { (name, cells) -> if (name == row) cells.filterIndexed { index, _ -> index != group } else cells }
        fun shown() = matrix()[row]?.getOrNull(group)?.allowed
        view.waitUntil { shown() == allowed && matrix().others() == before.others() }
        assertAll(
            { assertEquals(allowed, shown(), "Bước $step: ô $row của ${GROUPS_EN[group]}") },
            { assertEquals(before.others(), matrix().others(), "Bước $step: các ô khác của bảng quyền") },
        )
    }

    /** Bảng quyền trên trang về đúng [before]. */
    fun assertShown(before: Map<String, List<Cell>>, step: Int) {
        view.waitUntil { matrix() == before }
        assertEquals(before, matrix(), "Bước $step: bảng quyền về như trước khi đổi")
    }

    /** Các khóa API của [permission]. */
    fun keysOf(permission: Permission): List<String> = PermissionMatrix.keysOf(permission, keys)

    /** Quyền ban đầu, riêng [permission] của nhóm thứ [group] là [value]. */
    fun baselineWith(group: Int, permission: Permission, value: String): Map<String, Map<String, String>> =
        baseline + (GROUPS_EN[group] to baseline.getValue(GROUPS_EN[group]) + keysOf(permission).associateWith { value })

    /** Ô của [actual] đang lệch quyền ban đầu. */
    fun offBaseline(actual: Map<String, Map<String, String>>): List<String> = PermissionMatrix.differences(baseline, actual)

    /**
     * API đang giữ [value] cho [permission] của nhóm thứ [group]. Gọi trước khi gửi request mà nhóm đó phải bị cấm:
     * quyền chưa tắt trên API thì request sẽ tạo bản ghi thật mà test không gỡ được.
     */
    fun assertApplied(group: Int, permission: Permission, value: String, actual: Map<String, Map<String, String>>, step: Int) {
        val cells = actual[GROUPS_EN[group]].orEmpty()
        assertEquals(keysOf(permission).associateWith { value }, keysOf(permission).associateWith { cells[it] },
            "Bước $step: quyền của ${GROUPS_EN[group]} trong API trước khi gửi request")
    }

    /**
     * Gửi request sửa quyền nhóm thứ [group] mà API phải từ chối, trả mã nhận được. API lỡ nhận thì [undo] chạy khi ca kết thúc.
     * [send] không có phản hồi thì request có thể được ghi muộn: chờ nó ghi xong rồi mới trả lại.
     */
    fun sendRefusedEdit(group: Int, undo: () -> Unit, send: () -> Int): Int {
        var answered = false
        session.onTeardown(RESTORE) {
            assertAll(
                { if (!answered) awaitWrite(GROUPS_EN[group]) { now -> offBaseline(now).isNotEmpty() } },
                { if (!isBackToBaseline()) undo() },
                { assertBackToBaseline() },
            )
        }
        return send().also { answered = true }
    }

    /** Quyền đã đọc được và khớp mốc ban đầu; chưa đọc được thì coi như còn lệch. */
    fun isBackToBaseline(): Boolean = session.read()?.let(::offBaseline)?.isEmpty() == true

    /** Chờ quyền 4 nhóm về mốc ban đầu; còn lệch thì Fail và liệt kê từng ô phải sửa bằng tay. */
    fun assertBackToBaseline() {
        if (isBackToBaseline()) return
        session.restorePage().waitUntil(condition = ::isBackToBaseline)
        val left = session.read()?.let(::offBaseline) ?: listOf("không đọc được API, quyền cần trả về: $baseline")
        assertEquals(emptyList<String>(), left, "Trả lại: quyền nhóm còn lệch, cần sửa bằng tay")
    }

    private fun write(permission: Permission, value: String) = keysOf(permission).forEach { changed[it] = value }

    private fun switchOn(name: String): Boolean? = view.switches().singleOrNull { it.name == name }?.on

    private fun openDialog(page: PermissionGroupsPage, group: Int, what: String) {
        page.clickCardAction(group)
        assertTrue(page.waitUntil(OPEN_LIMIT) { page.dialogOpen() && page.switches().isNotEmpty() }, "$what: hộp chỉnh sửa quyền mở, có các công tắc")
        assertTrue(GROUPS_EN[group] in page.dialogTitle(), "$what: hộp là của ${GROUPS_EN[group]}")
    }

    /** Phần nào lỗi thì phần sau vẫn chạy, để ca luôn kết thúc bằng danh sách ô còn lệch. */
    private fun restore() = assertAll(
        {
            // Lần lưu cuối có thể còn đang chạy khi ca dừng giữa chừng: chờ nó ghi xong rồi mới đọc.
            lastSaved?.let { saved ->
                awaitWrite(saved.group) { now -> now[saved.group]?.let { cells -> saved.cells.all { (key, value) -> cells[key] == value } } == true }
            }
        },
        { if (!isBackToBaseline()) resetOnScreen() },
        { assertBackToBaseline() },
    )

    /** Chờ API có lần ghi quyền của [group]. Hết giờ mà chưa thấy thì Fail: quyền đọc được lúc này còn đúng nhưng lần ghi có thể tới sau khi ca kết thúc. */
    private fun awaitWrite(group: String, landed: (Map<String, Map<String, String>>) -> Boolean) =
        assertTrue(session.restorePage().waitUntil { session.read()?.let(landed) == true },
            "Trả lại: chưa thấy API ghi xong lần sửa quyền cuối của $group, lần ghi có thể tới muộn, cần kiểm quyền nhóm này bằng tay")

    /** Chỉ sửa nhóm mà ca đã mở hộp và đang lệch. Nhóm khác bị lệch thì không tự sửa, chỉ báo ở [assertBackToBaseline]. */
    private fun resetOnScreen() {
        val page = session.openRestoreGroups()
        val now = session.read()
        assertAll(initial.filterKeys { group -> now?.get(GROUPS_EN[group]) != baseline.getValue(GROUPS_EN[group]) }.map { (group, state) ->
            Executable { reset(page, group, state) }
        })
    }

    private fun reset(page: PermissionGroupsPage, group: Int, state: Initial) {
        openDialog(page, group, "Trả lại")
        val switches = page.switches()
        assertEquals(state.switches.size, switches.size, "Trả lại: số công tắc của ${GROUPS_EN[group]}")
        state.switches.forEachIndexed { index, on -> if (switches[index].on != on) page.toggleAt(index) }
        if (state.level >= 0 && !page.userChoices()[state.level].selected) page.pressUserChoice(state.level)
        page.save()
        assertTrue(page.waitUntil(OPEN_LIMIT) { !page.dialogOpen() }, "Trả lại: hộp quyền của ${GROUPS_EN[group]} đóng sau khi lưu")
    }
}

/** Mở tab nhóm quyền ở tab trình duyệt của [window], đang đăng nhập bằng tài khoản có trang User Management ở chế độ EN. */
internal fun openPermissionGroups(window: BasePage, what: String): PermissionGroupsPage {
    val users = window.onSameTab(::UserManagementPage)
    val groups = window.onSameTab(::PermissionGroupsPage)
    window.onSameTab(::NavBarPage).clickMenu(NavBarPage.USER_MANAGEMENT_EN)
    assertTrue(users.waitForTitle(UserManagementPage.TITLE_EN, OPEN_LIMIT), "$what: mở User Management")
    users.openTab(Tab.GROUPS)
    assertTrue(groups.waitForGroups(OPEN_LIMIT), "$what: tab nhóm quyền hiện các thẻ nhóm")
    return groups
}
