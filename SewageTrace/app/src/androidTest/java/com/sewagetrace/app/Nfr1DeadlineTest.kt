package com.sewagetrace.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sewagetrace.app.ai.CloudClassifier
import com.sewagetrace.app.ai.CloudException
import com.sewagetrace.app.data.AppContextHolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.TimeUnit

/**
 * NFR-1 实测（慢响应场景）：响应头立刻返回，首字节 10 s 后才到，再停顿 14 s。
 * 单次云端调用必须在 20 s 内回退并给出 `timeout` 原因。
 *
 * 服务器是测试进程内的裸 ServerSocket（与 CloudClassifier 同机、连 127.0.0.1），
 * 不依赖 adb reverse 或主机网络。每次 run 打印
 * `NFR1_SLOW run=<n> elapsed_ms=<ms> reason=<reason>`
 * 由宿主脚本从 logcat 收集，写成 docs/test-evidence/timing/slow-response-v21.csv。
 */
@RunWith(AndroidJUnit4::class)
class Nfr1DeadlineTest {

    private lateinit var ctx: android.content.Context
    private lateinit var fixture: File

    @Before fun setUp() {
        ctx = InstrumentationRegistry.getInstrumentation().targetContext
        AppContextHolder.init(ctx)
        fixture = File(ctx.cacheDir, "nfr1_fixture.jpg")
        if (!fixture.exists()) {
            val bmp = Bitmap.createBitmap(720, 540, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawColor(Color.rgb(40, 60, 70))
            val g = Paint().apply { color = Color.rgb(120, 90, 50); strokeWidth = 8f }
            for (i in 0..40) c.drawLine(0f, i * 12f, 720f, i * 12f + 40f, g)
            bmp.compress(Bitmap.CompressFormat.JPEG, 80, fixture.outputStream())
        }
    }

    /** 单个试次：起 1 次性的慢响应服务器，调用一次 analyze()，返回 (elapsedMs, reason) */
    private fun oneTrial(firstByteDelayMs: Long, gapMs: Long): Pair<Long, String> {
        val server = ServerSocket(0)
        val p = server.localPort
        val t = Thread {
            try {
                val sock = server.accept()
                sock.use { s ->
                    val input = s.getInputStream()
                    val out = s.getOutputStream()
                    val buf = ByteArray(8192)
                    val sb = StringBuilder()
                    var total = 0
                    while (total < 65536) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        sb.append(String(buf, 0, n, Charsets.ISO_8859_1))
                        total += n
                        if (sb.contains("\r\n\r\n")) break
                    }
                    out.write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\n" +
                        "Content-Length: 2\r\nConnection: close\r\n\r\n").toByteArray())
                    out.flush()
                    Thread.sleep(firstByteDelayMs)
                    out.write('{'.code)
                    out.flush()
                    Thread.sleep(gapMs)
                    out.write('}'.code)
                    out.flush()
                }
            } catch (_: Exception) {
            } finally {
                runCatching { server.close() }
            }
        }.apply { isDaemon = true; start() }

        val c = CloudClassifier(
            apiKey = "sk-test",
            baseUrl = "http://127.0.0.1:$p",
        )
        val started = System.nanoTime()
        var reason = "none"
        try {
            c.analyze(fixture.absolutePath)
        } catch (e: CloudException) {
            reason = e.reason
        } catch (e: Exception) {
            reason = "exception:" + e.javaClass.simpleName
        }
        val elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)
        t.join(2000)
        return elapsed to reason
    }

    @Test fun slowResponse_tenTrials_allFallbackWithin20s() {
        val elapsedList = mutableListOf<Long>()
        for (run in 1..10) {
            val (ms, reason) = oneTrial(firstByteDelayMs = 10_000, gapMs = 14_000)
            println("NFR1_SLOW run=$run elapsed_ms=$ms reason=$reason")
            elapsedList += ms
            assertEquals("run $run fallback reason", "timeout", reason)
            assertTrue("run $run elapsed ${ms}ms should be <= 20s", ms <= 20_000)
            if (run < 10) Thread.sleep(2_000)
        }
        val sorted = elapsedList.sorted()
        println("NFR1_SLOW_SUMMARY median=${sorted[4]} p95=${sorted[9]} min=${sorted.first()} max=${sorted.last()}")
        assertTrue("all trials within 20s", sorted.all { it <= 20_000 })
    }

    @Test fun defaults_matchNfr1Budget() {
        assertTrue(CloudClassifier.TOTAL_BUDGET_SECONDS <= 20)
        assertTrue(CloudClassifier.TOTAL_BUDGET_MS <= 20_000)
        assertTrue(
            CloudClassifier.TOTAL_BUDGET_MS <=
                (CloudClassifier.CONNECT_TIMEOUT_SECONDS + CloudClassifier.DEFAULT_READ_TIMEOUT_SECONDS) * 1000L
        )
    }
}
