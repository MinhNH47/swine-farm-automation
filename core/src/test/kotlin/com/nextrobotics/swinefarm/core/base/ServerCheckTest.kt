package com.nextrobotics.swinefarm.core.base

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.assertThrows
import java.io.IOException
import java.util.concurrent.CountDownLatch

@Timeout(5)
class ServerCheckTest {
    @Test
    fun stopsOnFirstResponse() {
        for (successAt in 1..3) {
            var calls = 0
            ServerCheck.checkResponse("case", 500) {
                if (++calls < successAt) throw IOException()
            }
            assertEquals(successAt, calls)
        }
    }

    @Test
    fun failsOnlyCurrentCaseAfterThreeErrors() {
        var calls = 0
        val failure = assertThrows<AssertionError> {
            ServerCheck.checkResponse("first", 500) {
                calls++
                throw IOException("private detail")
            }
        }
        assertEquals(3, calls)
        assertEquals("first · Không kết nối được máy chủ sau 3 lần (tối đa 500 ms/lần)", failure.message)
        ServerCheck.checkResponse("second", 500) { calls++ }
        assertEquals(4, calls)
    }

    @Test
    fun cancelsUnresponsiveProbes() {
        val cancelled = CountDownLatch(3)
        assertThrows<AssertionError> {
            ServerCheck.checkResponse("case", 150) {
                try {
                    CountDownLatch(1).await()
                } finally {
                    cancelled.countDown()
                }
            }
        }
        assertTrue(cancelled.await(1, java.util.concurrent.TimeUnit.SECONDS))
    }
}
