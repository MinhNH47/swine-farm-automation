package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage

/** Kỳ vọng của 12 dòng trong Testcases, dùng cả khi đọc tài liệu và khi quan sát UI. */
internal class RoleAcceptanceMatrix(val role: Role) {
    private val admin = role == Role.SYSTEM_ADMIN
    val addUsers = role != Role.OPERATOR
    val sidebar = if (addUsers) NavBarPage.MENU_EN else NavBarPage.MENU_EN - NavBarPage.USER_MANAGEMENT_EN
    val register = true
    val editProfiles = role != Role.OPERATOR
    val createPigForm = true
    val reviewEvents = role != Role.OPERATOR
    val configureCameras = role != Role.OPERATOR
    val saveGateTimes = role != Role.OPERATOR
    val addUserGroups = PermissionGroupsPage.GROUPS_EN.drop(role.ordinal + 1)
    val editGroups = admin
    val readAudit = admin
    val restartEdge = role != Role.OPERATOR
    val deleteLowerUser = admin

    fun documentRows(): Map<String, String> = mapOf(
        "1" to sidebar.joinToString("|"),
        "2" to allowed(register),
        "3" to allowed(editProfiles),
        "4" to allowed(createPigForm),
        "5" to allowed(reviewEvents),
        "6" to allowed(configureCameras),
        "7" to allowed(saveGateTimes),
        "8" to if (addUsers) addUserGroups.joinToString("|") else "absent",
        "9" to userPage(editGroups),
        "10" to if (readAudit) "allowed" else "absent",
        "11" to allowed(restartEdge),
        "12" to userPage(deleteLowerUser),
    )

    private fun userPage(value: Boolean) = if (addUsers) allowed(value) else "absent"

    private fun allowed(value: Boolean) = if (value) "allowed" else "unavailable"
}
