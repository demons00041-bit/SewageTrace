package com.sewagetrace.app

import com.sewagetrace.app.ai.CloudClassifier
import com.sewagetrace.app.ai.CloudException
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * NFR-1：一次云端调用的整体截止时间 ≤20s。
 *
 * 复现线上文档记录的失败场景：服务器立刻回 200 + 响应头，随后第一个字节迟到 10s、
 * 再停顿 14s。只靠 connect(8s) + read(12s) 会放过 20s（实测 22s）；
 * 这里验证整体截止时间能在预算内回退，并抛出 timeout 原因。
 */
class CloudDeadlineTest {

    private fun startSlowServer(firstByteDelayMs: Long, gapBeforeLastMs: Long): Pair<HttpServer, Int> {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val done = CountDownLatch(1)
        server.createContext("/chat/completions") { ex ->
            // 立刻回响应头 + 声明 2 字节正文
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, 2)
            try {
                Thread.sleep(firstByteDelayMs)
                ex.responseBody.write('{'.code)
                ex.responseBody.flush()
                Thread.sleep(gapBeforeLastMs)
                ex.responseBody.write('}'.code)
                ex.responseBody.flush()
            } catch (e: Exception) {
                // 客户端在截止时间断开连接，写失败是预期结果
            } finally {
                runCatching { ex.close() }
                done.countDown()
            }
        }
        server.executor = null
        server.start()
        return server to server.address.port
    }

    @Test fun slowBody_abortsWithinOverallDeadline() {
        val (server, port) = startSlowServer(firstByteDelayMs = 10_000, gapBeforeLastMs = 14_000)
        try {
            val c = CloudClassifier(
                apiKey = "sk-test",
                baseUrl = "http://127.0.0.1:$port",
                timeoutSeconds = 12,
                totalBudgetMs = 3_000
            )
            val started = System.nanoTime()
            var caught: CloudException? = null
            try {
                c.post("{}".toByteArray(), System.currentTimeMillis() + 3_000)
            } catch (e: CloudException) {
                caught = e
            }
            val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)
            assertTrue("应抛出 CloudException", caught != null)
            assertEquals("timeout", caught!!.reason)
            // 允许 1.5s 的调度/断开余量；远小于旧实现的 22s
            assertTrue("整体耗时 $elapsedMs ms 应接近 3s 预算", elapsedMs in 2_500..5_000)
        } finally {
            server.stop(0)
        }
    }

    @Test fun defaultBudgetConstants_matchNfr1() {
        assertTrue(CloudClassifier.TOTAL_BUDGET_SECONDS <= 20)
        // 整体预算 = 20s 减去调度余量，必须不超过 connect + read 之和
        assertTrue(CloudClassifier.TOTAL_BUDGET_MS <= 20_000)
        assertTrue(
            CloudClassifier.TOTAL_BUDGET_MS <=
                (CloudClassifier.CONNECT_TIMEOUT_SECONDS + CloudClassifier.DEFAULT_READ_TIMEOUT_SECONDS) * 1000L
        )
    }
}
