package com.nextrobotics.swinefarm.tests.playback

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.slf4j.helpers.MessageFormatter
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy

/** Logger cho bài offline: ghi các dòng thuộc [levels] vào [lines], mọi lời gọi vẫn chuyển cho logger thật. */
internal fun capturedLog(lines: MutableList<String>, vararg levels: String): Logger {
    val real = LoggerFactory.getLogger("offline")
    return Proxy.newProxyInstance(Logger::class.java.classLoader, arrayOf(Logger::class.java)) { _, method, args ->
        if (method.name in levels) {
            val values = args.orEmpty().drop(1).flatMap { if (it is Array<*>) it.toList() else listOf(it) }
            lines += MessageFormatter.arrayFormat(args.orEmpty().first().toString(), values.toTypedArray()).message
        }
        try {
            method.invoke(real, *args.orEmpty())
        } catch (e: InvocationTargetException) {
            throw e.targetException
        }
    } as Logger
}
