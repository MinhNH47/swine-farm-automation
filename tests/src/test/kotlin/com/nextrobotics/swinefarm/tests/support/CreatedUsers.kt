package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.UserListSpec.Account
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Companion.GROUPS_EN
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import org.junit.jupiter.api.Assertions.assertTrue

/** Chỉ nhận email mới sau khi thao tác tạo thành công, ràng buộc cả ID để không xóa bản ghi thay thế. */
internal class CreatedUsers {
    private val reserved = mutableSetOf<String>()
    private val owned = linkedMapOf<String, String>()
    val pending get() = owned.keys.toList()

    fun before(email: String, rows: List<Account>, step: Int) {
        assertTrue(email.isNotBlank() && rows.none { it.matches(email) }, "Bước $step: email thử phải chưa tồn tại")
        reserved += email
    }

    fun record(email: String, rows: List<Account>, step: Int) {
        if (!reserved.remove(email)) blockedAt(step, "chưa kiểm email trước khi tạo")
        val account = rows.singleOrNull { it.matches(email) }
        val id = account?.id
        if (account?.email != email || id.isNullOrBlank() || rows.count { it.id == id } != 1 ||
            account.role !in GROUPS_EN.drop(1)) blockedAt(step, "API cần trả đúng email, nhóm dưới và ID duy nhất vừa tạo")
        owned[email] = id
    }

    fun checkedId(email: String, rows: List<Account>, step: Int): String {
        val id = owned[email] ?: blockedAt(step, "chưa xác nhận tạo tài khoản trong lần chạy này")
        val row = rows.singleOrNull { it.matches(email) }
        assertTrue(row?.email == email && row.id == id && row.role in GROUPS_EN.drop(1) && rows.count { it.id == id } == 1,
            "Bước $step: dừng trước khi xóa vì tài khoản đã thay đổi")
        return id
    }

    fun remove(view: UserManagementPage, email: String, step: Int, accounts: () -> List<Account>) {
        val (template, yes, no) = devValues("SF_TCUSER_DELETE_DIALOG", step, 3)
        if ("{email}" !in template || yes == no) blockedAt(step, "SF_TCUSER_DELETE_DIALOG cần {email} và hai nút khác nhau")
        checkedId(email, accounts(), step)
        assertTrue(view.deleteConfirmed(email, template, yes, no), "Bước $step: sai dòng, nút hoặc hộp xác nhận xóa")
        assertTrue(view.waitUntil { view.rows().let { rows -> rows.isNotEmpty() && rows.none { it.email == email } } },
            "Bước $step: dòng tài khoản phải biến mất")
        verifyGone(email, accounts(), step)
    }

    fun verifyGone(email: String, rows: List<Account>, step: Int) {
        assertTrue(email in owned && rows.none { it.matches(email) || it.id == owned[email] }, "Bước $step: API còn tài khoản vừa xóa")
        owned.remove(email)
    }
}
