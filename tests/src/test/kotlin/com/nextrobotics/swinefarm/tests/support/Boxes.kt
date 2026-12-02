package com.nextrobotics.swinefarm.tests.support

import com.microsoft.playwright.options.BoundingBox
import kotlin.math.abs

// So sánh vị trí, kích thước (px) của phần tử. Tham số null (phần tử không hiển thị) luôn cho kết quả false.

/** [actual] lệch [expected] không quá [tolerance] px. */
fun near(actual: Double?, expected: Double, tolerance: Double = 1.0): Boolean =
    actual != null && abs(actual - expected) <= tolerance

/** 2 khối trùng vị trí và kích thước (sai số 1 px). */
fun sameBox(a: BoundingBox?, b: BoundingBox?): Boolean =
    a != null && b != null && near(a.x, b.x) && near(a.y, b.y) && near(a.width, b.width) && near(a.height, b.height)

/** [a] nằm dưới [b]: mép trên của a không cao hơn mép dưới của b. */
fun below(a: BoundingBox?, b: BoundingBox?): Boolean = a != null && b != null && a.y >= b.y + b.height - 1

/** [a] nằm bên trái [b] và cùng hàng. */
fun leftOf(a: BoundingBox?, b: BoundingBox?): Boolean =
    a != null && b != null && a.x + a.width <= b.x + 1 && sameRow(a, b)

/** 2 khối giao nhau theo chiều dọc (cùng hàng). */
fun sameRow(a: BoundingBox?, b: BoundingBox?): Boolean =
    a != null && b != null && a.y < b.y + b.height && b.y < a.y + a.height
