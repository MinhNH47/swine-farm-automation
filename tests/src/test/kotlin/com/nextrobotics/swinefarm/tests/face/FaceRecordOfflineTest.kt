package com.nextrobotics.swinefarm.tests.face

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.pages.face.FaceCapturePage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.Field
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Cách đọc form đăng ký, khối chụp và bảng hồ sơ trên trang tự viết, ở những chỗ đọc sai thì ca vẫn đạt. */
class FaceRecordOfflineTest {

    @Test
    @DisplayName("Ô User ID bị phát hiện cả khi có nhãn lẫn khi chỉ có chữ gợi ý")
    fun findsUserIdField() {
        fun check(extra: String, expected: Boolean) = screen(form(extra)) { page ->
            assertTrue(FaceRegistrationPage(page).waitForForm(1_000), "form đã hiện")
            assertEquals(expected, FaceRegistrationPage(page).hasUserIdField(), extra)
        }
        check("", false)
        check("<input type='hidden' name='userId'>", false)
        check("<div><label>User ID</label><input></div>", true)
        check("<div><input placeholder='Leave blank to auto-generate a User ID'></div>", true)
    }

    @Test
    @DisplayName("Cổng ở dòng gợi ý là để trống, web tự chọn cổng đầu thì không phải để trống")
    fun blankGate() {
        fun gate(hint: String) = "<div><label>Gate</label><select>$hint<option value='g1'>Cổng 1</option></select></div>"
        screen(form(gate("<option value=''>Select gate</option>"))) { assertEquals("", FaceRegistrationPage(it).value(Field.GATE)) }
        screen(form(gate(""))) { assertEquals("Cổng 1", FaceRegistrationPage(it).value(Field.GATE)) }
    }

    @Test
    @DisplayName("Lý do từ chối ảnh: nhãn đỏ trong khung hoặc dòng chữ đỏ; nhãn xanh, nút đỏ, chữ xám không phải lý do")
    fun readsPhotoProblem() {
        fun check(body: String, expected: String?) = screen(
            "<div class='rounded'><h2>FACE CAPTURE</h2>$body<button>Capture Face</button></div>",
        ) { assertEquals(expected, FaceCapturePage(it).problem(), body) }
        check("<div class='bg-gray-900' style='width:200px;height:100px'></div><p>Ảnh JPG, PNG</p>", null)
        check("<button style='color:#e7000b'><span>Remove</span></button>", null)
        check("<p style='color:#00a63e'>Photo accepted</p>", null)
        check("<p style='color:#e7000b'>Photo is blurry</p>", "Photo is blurry")
        check(
            "<div class='bg-gray-900' style='width:200px;height:100px'><span class='bg-red-500' style='background:#fb2c36;color:#fff'>Too dark</span></div>",
            "Too dark",
        )
    }

    @Test
    @DisplayName("Ô FACE IMAGE có ảnh hỏng hoặc trống thì không tính là có ảnh")
    fun readsFaceImage() {
        fun check(image: String, expected: Boolean) = screen(table(image)) { page ->
            val profiles = FaceProfilesPage(page)
            assertEquals(expected, profiles.waitUntil(1_000) { profiles.hasFaceImage(profiles.rows().single()) }, image)
        }
        check("", false)
        check("<img src='data:image/png;base64,AAAA' width='20' height='20'>", false)
        check("<img src='$PIXEL' width='20' height='20'>", true)
    }

    @Test
    @DisplayName("Bảng hồ sơ: thứ tự cột, chân bảng và dòng trống")
    fun readsProfileTable() = screen(table("")) { page ->
        val profiles = FaceProfilesPage(page)
        val row = profiles.rows().single()
        assertAll(
            { assertEquals("TC Goc 1", row.text(Column.FULL_NAME)) },
            { assertEquals("Active", row.text(Column.STATUS)) },
            { assertFalse(profiles.offersDelete(row)) },
            { assertNull(profiles.count(), "chưa có chân bảng thì không coi là 0 hồ sơ") },
        )
    }

    private fun form(extra: String) =
        "<div class='rounded'><h2>PERSON INFORMATION</h2><div><label>Full Name</label><input></div>$extra</div>"

    private fun table(image: String): String {
        val cells = listOf("AUTO-1", "TC Goc 1", "Employee", "—", "—", image, "—", "—", "Active", "26/12/2026 08:00:00", "<button>Edit</button>")
        return "<table><thead><tr><th>USER ID</th></tr></thead><tbody><tr>${cells.joinToString("") { "<td>$it</td>" }}</tr></tbody></table>"
    }

    private fun screen(body: String, check: (Page) -> Unit) =
        withMarkup("<main><div><div><h1>FaceID Access Control</h1></div></div>$body</main>", check)

    private companion object {
        /** Ảnh PNG 1×1. */
        const val PIXEL = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
    }
}
