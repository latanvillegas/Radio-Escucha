package studio.latanvillegas.openradio

import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.repeatOnLifecycle
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.awaitCancellation
import org.json.JSONObject
import java.io.IOException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import studio.latanvillegas.openradio.data.*
import studio.latanvillegas.openradio.util.PlaybackRequestPolicy
import java.io.Closeable
import java.net.InetAddress
import java.net.Proxy
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ForegroundUpdatesIntegrationTest {
    private class Owner : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this)
        override val lifecycle: Lifecycle get() = registry
    }

    // Real TCP/HTTP loopback. The held response cannot finish without cancellation.
    private class LocalServer(private val holdBody: Boolean) : Closeable {
        private val listener = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        private val accepted = AtomicReference<Socket?>()
        val headersSent = CompletableFuture<Unit>()
        val disconnected = CompletableFuture<Boolean>()
        val url = "http://127.0.0.1:" + listener.localPort + "/releases/latest"
        private val worker = Thread({
            try {
                listener.accept().use { socket ->
                    accepted.set(socket)
                    socket.soTimeout = 15_000
                    val input = socket.getInputStream().bufferedReader(Charsets.US_ASCII)
                    check(input.readLine()?.startsWith("GET /releases/latest ") == true)
                    while (true) {
                        val line = input.readLine() ?: error("EOF before request headers")
                        if (line.isEmpty()) break
                    }
                    val body = if (holdBody) "{" else "{\"ok\":true}"
                    val length = if (holdBody) 128 else body.toByteArray(Charsets.UTF_8).size
                    val out = socket.getOutputStream()
                    out.write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: " +
                        length + "\r\nConnection: close\r\n\r\n" + body).toByteArray(Charsets.UTF_8))
                    out.flush()
                    headersSent.complete(Unit)
                    if (holdBody) {
                        disconnected.complete(input.read() == -1)
                    }
                }
            } catch (e: Exception) {
                headersSent.completeExceptionally(e)
                disconnected.completeExceptionally(e)
            }
        }, "openradio-loopback-test").apply { isDaemon = true; start() }

        override fun close() {
            listener.close()
            accepted.get()?.close()
            worker.join(3000)
            check(!worker.isAlive) { "Loopback thread leaked" }
        }
    }

    private suspend fun <T> waitFor(future: CompletableFuture<T>): T =
        withContext(Dispatchers.IO) { future.get(8, TimeUnit.SECONDS) }

    private fun client() = OkHttpClient.Builder()
        .proxy(Proxy.NO_PROXY)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).build()

    private fun cleanup(client: OkHttpClient) {
        client.dispatcher.cancelAll()
        client.connectionPool.evictAll()
        client.dispatcher.executorService.shutdownNow()
    }

    @Test fun cancellationDuringBodyReadClosesRealSocketAndDiscardsResult() = runTest {
        val http = client()
        try {
            LocalServer(true).use { server ->
                val call = AtomicReference<Call>()
                val factory = Call.Factory { request -> http.newCall(request).also { call.set(it) } }
                var delivered = false
                val job = launch {
                    ReleaseLookup.fetch(factory, server.url)
                    delivered = true
                }
                runCurrent()
                waitFor(server.headersSent)
                job.cancelAndJoin()
                assertTrue(call.get().isCanceled())
                assertTrue(waitFor(server.disconnected))
                assertFalse(delivered)
            }
        } finally { cleanup(http) }
    }

    @Test fun resumedLifecycleCancelsOnPauseAndResumesWithNewRequest() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val http = client()
        val owner = Owner()
        try {
            LocalServer(true).use { first ->
                LocalServer(false).use { second ->
                    var started = 0
                    var delivered = 0
                    val firstCall = AtomicReference<Call>()
                    val factory = Call.Factory { request ->
                        http.newCall(request).also { if (started == 1) firstCall.set(it) }
                    }
                    owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
                    val job = launch {
                        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                            started++
                            val url = if (started == 1) first.url else second.url
                            val result = ReleaseLookup.fetch(factory, url)
                            assertTrue(result.getBoolean("ok"))
                            delivered++
                        }
                    }
                    try {
                        runCurrent()
                        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
                        runCurrent()
                        assertEquals(0, started)
                        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
                        runCurrent()
                        waitFor(first.headersSent)
                        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                        runCurrent()
                        assertTrue(firstCall.get().isCanceled())
                        assertTrue(waitFor(first.disconnected))
                        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
                        runCurrent()
                        advanceTimeBy(UpdatePolicy.INTERVAL * 2)
                        runCurrent()
                        assertEquals(1, started)
                        assertEquals(0, delivered)
                        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
                        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
                        runCurrent()
                        waitFor(second.headersSent)
                        // Real callback completion, not just a simulated timer.
                        withContext(Dispatchers.IO) {
                            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8)
                            while (http.dispatcher.runningCallsCount() != 0 && System.nanoTime() < deadline) {
                                Thread.sleep(10)
                            }
                            check(http.dispatcher.runningCallsCount() == 0)
                        }
                        runCurrent()
                        assertEquals(2, started)
                        assertEquals(1, delivered)
                        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
                        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
                        runCurrent()
                        assertTrue(job.isCompleted)
                    } finally {
                        job.cancelAndJoin()
                    }
                }
            }
        } finally {
            cleanup(http)
            Dispatchers.resetMain()
        }
    }

    @Test fun lifecycleTimerStopsWhileNotResumedAndRestartsOnlyOnResume() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val owner = Owner()
        try {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            var ticks = 0
            val job = launch {
                owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    foregroundUpdateTriggers(true).collect { ticks++ }
                }
            }
            try {
                runCurrent()
                owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
                owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
                runCurrent()
                assertEquals(1, ticks)
                advanceTimeBy(UpdatePolicy.INTERVAL - 1)
                runCurrent()
                assertEquals(1, ticks)
                advanceTimeBy(1)
                runCurrent()
                assertEquals(2, ticks)
                owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                runCurrent()
                advanceTimeBy(UpdatePolicy.INTERVAL * 2)
                runCurrent()
                assertEquals(2, ticks)
                owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
                runCurrent()
                assertEquals(3, ticks)
                owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
                owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
                runCurrent()
                advanceTimeBy(UpdatePolicy.INTERVAL)
                runCurrent()
                assertEquals(3, ticks)
                assertTrue(job.isCompleted)
            } finally { job.cancelAndJoin() }
        } finally { Dispatchers.resetMain() }
    }

    @Test fun concurrentNotificationClaimsOnlyOneWinnerAndPersistHighWaterMark() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_concurrent_update_claims", Context.MODE_PRIVATE)
        assertTrue(prefs.edit().clear().commit())
        val pool = Executors.newFixedThreadPool(4)
        val gate = CountDownLatch(1)
        try {
            val results = (1..12).map {
                pool.submit<Boolean> {
                    check(gate.await(5, TimeUnit.SECONDS))
                    UpdateNotificationPolicy.claim(prefs, 102, 100)
                }
            }
            gate.countDown()
            assertEquals(1, results.count { it.get(8, TimeUnit.SECONDS) })
            assertEquals(102, prefs.getInt("last_notified_code", -1))
            assertFalse(UpdateNotificationPolicy.claim(prefs, 102, 100))
            assertFalse(UpdateNotificationPolicy.claim(prefs, 101, 100))
            assertTrue(UpdateNotificationPolicy.claim(prefs, 103, 100))
        } finally {
            gate.countDown()
            pool.shutdownNow()
            pool.awaitTermination(5, TimeUnit.SECONDS)
            prefs.edit().clear().commit()
        }
    }

    @Test fun cancelledAttemptRestoresPreviousThrottleAndPersistsCooldown() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_cancelled_attempt", Context.MODE_PRIVATE)
        val previous = 1_000L
        var now = previous + UpdatePolicy.INTERVAL
        assertTrue(prefs.edit().clear().putLong("last_attempt", previous)
            .putString("cached_release", "stale").commit())
        try {
            val job = launch {
                recordReleaseAttempt(prefs, { now }) { awaitCancellation() }
            }
            runCurrent()
            assertEquals(now, prefs.getLong("last_attempt", -1))
            assertFalse(prefs.contains("cached_release"))
            now += 500L
            job.cancelAndJoin()
            assertEquals(previous, prefs.getLong("last_attempt", -1))
            assertEquals(now, prefs.getLong("last_cancelled_attempt", -1))
            assertFalse(prefs.contains("cached_release"))
            assertTrue(UpdatePolicy.due(now, previous))
            assertEquals(60_000L, UpdatePolicy.cancellationRetryDelay(now, now))
            assertEquals(1L, UpdatePolicy.cancellationRetryDelay(now + 59_999, now))
            assertEquals(0L, UpdatePolicy.cancellationRetryDelay(now + 60_000, now))
            assertEquals(60_000L, UpdatePolicy.cancellationRetryDelay(now - 1, now))
        } finally { prefs.edit().clear().commit() }
    }

    @Test fun ordinaryFailureAndCompletedAttemptKeepSixHourThrottle() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_completed_attempt", Context.MODE_PRIVATE)
        val now = 123456789L
        assertTrue(prefs.edit().clear().putLong("last_cancelled_attempt", now - 60_000).commit())
        try {
            try {
                recordReleaseAttempt(prefs, { now }) { throw IOException("controlled failure") }
                fail("Expected IOException")
            } catch (_: IOException) {
                assertEquals(now, prefs.getLong("last_attempt", -1))
                assertFalse(prefs.contains("last_cancelled_attempt"))
                assertFalse(UpdatePolicy.due(now + 60_000, now))
            }
            val next = now + UpdatePolicy.INTERVAL
            assertNull(recordReleaseAttempt(prefs, { next }) { JSONObject() })
            assertEquals(next, prefs.getLong("last_attempt", -1))
            assertFalse(prefs.contains("last_cancelled_attempt"))
            assertFalse(UpdatePolicy.due(next + UpdatePolicy.INTERVAL - 1, next))
        } finally { prefs.edit().clear().commit() }
    }

    @Test fun sixHourThrottleAndClockRollbackBoundaries() {
        val last = 123456789L
        assertFalse(UpdatePolicy.due(last - 1, last))
        assertFalse(UpdatePolicy.due(last, last))
        assertFalse(UpdatePolicy.due(last + UpdatePolicy.INTERVAL - 1, last))
        assertTrue(UpdatePolicy.due(last + UpdatePolicy.INTERVAL, last))
        assertTrue(UpdatePolicy.due(last + UpdatePolicy.INTERVAL + 1, last))
    }

    @Test fun playbackPolicyRejectsUntrustedExternalControllersAndUnauthorizedCommands() {
        assertFalse(PlaybackRequestPolicy.canConnect(false, false, false))
        assertFalse(PlaybackRequestPolicy.canBrowse(false, false, false))
        assertFalse(PlaybackRequestPolicy.canSelectCatalog(false, false, false))
        assertFalse(PlaybackRequestPolicy.allowsCustomCommand(false, false, true))
        assertTrue(PlaybackRequestPolicy.canConnect(false, true, false))
        assertTrue(PlaybackRequestPolicy.canBrowse(false, true, false))
        assertFalse(PlaybackRequestPolicy.allowsCustomCommand(false, false, false))
        assertTrue(PlaybackRequestPolicy.canConnect(false, false, true))
        assertFalse(PlaybackRequestPolicy.canSelectCatalog(false, false, true))
        assertTrue(PlaybackRequestPolicy.allowsCustomCommand(false, true, true))
        assertFalse(PlaybackRequestPolicy.allowsCustomCommand(false, true, false))
    }
}
