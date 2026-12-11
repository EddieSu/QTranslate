package com.github.ahatem.qtranslate.app

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StallGuardTest {
    private val still = { 0L }
    private fun moving(): () -> Long { val count = AtomicLong(); return { count.incrementAndGet() } }

    @Test
    fun `returns what the load returns`() = runBlocking {
        val result = awaitWhileProgressing(stallTimeoutMs = 1000, limitMs = 5000, pollIntervalMs = 10, progress = still) {
            delay(50)
            "loaded"
        }
        assertEquals("loaded", result)
    }

    @Test
    fun `a slow load that keeps progressing is waited for past the stall timeout`() = runBlocking {
        val result = awaitWhileProgressing(stallTimeoutMs = 100, limitMs = 5000, pollIntervalMs = 10, progress = moving()) {
            delay(400)
            "loaded"
        }
        assertEquals("loaded", result)
    }

    @Test
    fun `a load that stops progressing is given up and cancelled`() = runBlocking {
        val cancelled = AtomicBoolean(false)
        val result = awaitWhileProgressing(stallTimeoutMs = 100, limitMs = 5000, pollIntervalMs = 10, progress = still) {
            try {
                awaitCancellation()
            } finally {
                cancelled.set(true)
            }
        }
        assertNull(result)
        assertTrue(cancelled.get())
    }

    @Test
    fun `a load still progressing at the limit is given up`() = runBlocking {
        val result = awaitWhileProgressing(stallTimeoutMs = 100, limitMs = 300, pollIntervalMs = 10, progress = moving()) {
            delay(10_000)
            "loaded"
        }
        assertNull(result)
    }
}
