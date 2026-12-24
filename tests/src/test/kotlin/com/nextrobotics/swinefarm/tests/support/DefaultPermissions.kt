package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec.Group
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Companion.GROUPS_EN

/** Quyền mặc định của 4 nhóm theo Testcases. */
internal object DefaultPermissions {
    /** Quyền mặc định theo thứ tự [PermissionGroupSpec.KEYS]; null là giá trị TC không nêu. */
    private val DEFAULTS: Map<String, List<String?>> = GROUPS_EN.zip(
        listOf(
            listOf("true", "true", null, "true", "true", "false"),
            listOf("true", "true", PermissionGroupSpec.USER_MANAGEMENT_ADD_DELETE, "true", "true", "false"),
            listOf("true", "true", PermissionGroupSpec.USER_MANAGEMENT_ADD, "true", "true", "false"),
            listOf("false", "false", PermissionGroupSpec.USER_MANAGEMENT_NONE, "false", "true", "false"),
        ),
    ).toMap()

    /** Các ô "nhóm / quyền" khác mặc định; rỗng khi mọi nhóm đang đúng. */
    fun mismatches(groups: List<Group>): List<String> = DEFAULTS.flatMap { (name, expected) ->
        val actual = groups.singleOrNull { it.name == name }?.permissions
        PermissionGroupSpec.KEYS.indices.filter { expected[it] != null && expected[it] != actual?.get(it) }
            .map { "$name / ${PermissionGroupSpec.KEYS[it]}" }
    }
}
