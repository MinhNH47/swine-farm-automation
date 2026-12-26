package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.opentest4j.AssertionFailedError

/** Phép kiểm nút thêm camera bị khóa, chạy trên trang tự viết, không mở web. */
class LockedAddButtonOfflineTest {

    @Test
    fun buttonThatStaysLockedPasses() = assertAll(
        { assertDoesNotThrow { check("disabled") } },
        { assertDoesNotThrow { check("""aria-disabled="true"""") } },
        { assertDoesNotThrow { check("""style="cursor: not-allowed"""") } },
    )

    /** Trang còn tải quyền nên nút khóa tạm: bấm ngay thì không mở hộp, 1,5 giây sau thì mở được. */
    @Test
    fun buttonThatIsOnlyLockedWhileLoadingFails() {
        val error = assertThrows(AssertionFailedError::class.java) {
            check("disabled", "setTimeout(() => add.disabled = false, 1500)")
        }
        assertTrue(error.message.orEmpty().startsWith("Bước 3: nút thêm camera phải bị khóa"))
    }

    @Test
    fun usableOrLookingLockedButtonThatOpensTheDialogFails() = assertAll(
        { assertThrows(AssertionFailedError::class.java) { check("") } },
        { assertThrows(AssertionFailedError::class.java) { check("""style="cursor: not-allowed" onclick="$OPEN"""") } },
        { assertThrows(AssertionFailedError::class.java) { check("""style="cursor: not-allowed" onclick="$OPEN_OTHER"""") } },
    )

    /** Nút không có dấu hiệu khóa nhưng bấm không mở hộp vẫn đạt; mở hộp nào cũng Fail, kể cả khi nút chỉ khóa tạm lúc tải. */
    @Test
    fun pressOnlyCheckIgnoresTheLookButNotTheDialog() = assertAll(
        { assertDoesNotThrow { check("", check = ::assertAddCameraOpensNothing) } },
        { assertDoesNotThrow { check("disabled", check = ::assertAddCameraOpensNothing) } },
        { assertThrows(AssertionFailedError::class.java) { check("""onclick="$OPEN"""", check = ::assertAddCameraOpensNothing) } },
        { assertThrows(AssertionFailedError::class.java) { check("""onclick="$OPEN_OTHER"""", check = ::assertAddCameraOpensNothing) } },
        { assertThrows(AssertionFailedError::class.java) { check("""disabled onclick="$OPEN"""", "setTimeout(() => add.disabled = false, 1500)", ::assertAddCameraOpensNothing) } },
        { assertThrows(AssertionFailedError::class.java) { check("hidden", check = ::assertAddCameraOpensNothing) } },
    )

    private fun check(attributes: String, script: String = "", check: (CameraManagementPage, Int) -> Unit = ::assertAddCameraLocked) = withMarkup(
        """<h1>Camera Management</h1><button id="add" $attributes>Add Camera</button><script>const add = document.getElementById('add'); $script</script>""",
    ) { check(CameraManagementPage(it), 3) }

    private companion object {
        const val OPEN = "document.body.insertAdjacentHTML('beforeend', '<div role=dialog><h2>Camera Info</h2></div>')"
        const val OPEN_OTHER = "document.body.insertAdjacentHTML('beforeend', '<div role=dialog><h2>New camera</h2></div>')"
    }
}
