package com.nextrobotics.swinefarm.core.base

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.assertThrows
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URI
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

    /** Web test không trả lời request có header Upgrade, nên máy chủ giả ở đây cũng vậy. */
    @Test
    fun reachesServerThatIgnoresUpgradeThenReportsItsLoss() {
        val server = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        val url = URI("http", null, server.inetAddress.hostAddress, server.localPort, "/", null, null).toString()
        Thread.startVirtualThread {
            runCatching {
                while (true) server.accept().use { socket ->
                    val request = socket.getInputStream().bufferedReader().lineSequence().takeWhile { it.isNotEmpty() }.toList()
                    if (request.none { it.startsWith("Upgrade", ignoreCase = true) }) {
                        socket.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                    }
                }
            }
        }
        server.use {
            ServerCheck.verify("case", url)
            ServerCheck.verifyCurrent()
        }
        assertThrows<AssertionError> { ServerCheck.verifyCurrent() }
        ServerCheck.reset()
        ServerCheck.verifyCurrent()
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
