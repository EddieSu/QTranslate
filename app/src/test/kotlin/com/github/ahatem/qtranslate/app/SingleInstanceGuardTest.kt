package com.github.ahatem.qtranslate.app

import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SingleInstanceGuardTest {
    @Test
    fun `second instance sends focus request and exits`() {
        val focused = CountDownLatch(1)
        assertTrue(SingleInstanceGuard.tryLock { focused.countDown() })
        try {
            assertFalse(SingleInstanceGuard.tryLock { })
            assertTrue(focused.await(5, TimeUnit.SECONDS))
        } finally {
            SingleInstanceGuard.release()
        }
    }

    @Test
    fun `a second launch by the same person is turned away and raises the running copy`() {
        val dir = Files.createTempDirectory("qt-instance").toFile()
        val focused = CountDownLatch(1)
        val running = InstanceLock(dir, "alice")
        assertTrue(running.tryLock { focused.countDown() })
        try {
            assertFalse(InstanceLock(dir, "alice").tryLock { })
            assertTrue(focused.await(5, TimeUnit.SECONDS))
        } finally {
            running.release()
        }
    }

    @Test
    fun `two people signed in at once each get their own copy`() {
        val dir = Files.createTempDirectory("qt-instance").toFile()
        val aliceFocused = CountDownLatch(1)
        val bobFocused = CountDownLatch(1)
        val alice = InstanceLock(dir, "alice")
        val bob = InstanceLock(dir, "bob")
        assertTrue(alice.tryLock { aliceFocused.countDown() })
        try {
            assertTrue(bob.tryLock { bobFocused.countDown() })
            try {
                // Bob's second launch reaches Bob's copy and leaves Alice's window alone.
                assertFalse(InstanceLock(dir, "bob").tryLock { })
                assertTrue(bobFocused.await(5, TimeUnit.SECONDS))
                assertFalse(aliceFocused.await(500, TimeUnit.MILLISECONDS))
            } finally {
                bob.release()
            }
        } finally {
            alice.release()
        }
    }

    @Test
    fun `the next launch after the running copy exits becomes the running copy`() {
        val dir = Files.createTempDirectory("qt-instance").toFile()
        val first = InstanceLock(dir, "alice")
        assertTrue(first.tryLock { })
        first.release()

        val focused = CountDownLatch(1)
        val second = InstanceLock(dir, "alice")
        assertTrue(second.tryLock { focused.countDown() })
        try {
            assertFalse(InstanceLock(dir, "alice").tryLock { })
            assertTrue(focused.await(5, TimeUnit.SECONDS))
        } finally {
            second.release()
        }
    }
}
