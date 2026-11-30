package com.nextrobotics.swinefarm.core.base

/**
 * Ngôn ngữ giao diện đặt vào `localStorage.cpf_lang` trước khi mở trang.
 * `"en"` (mặc định khi không gắn), `"vi"`, hoặc `""` để không đặt (giữ hành vi mặc định của web).
 * Gắn ở hàm test hoặc class test; gắn ở hàm được ưu tiên.
 */
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class UiLanguage(val value: String)
