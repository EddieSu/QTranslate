package com.github.ahatem.qtranslate.app

import java.io.File
import java.io.IOException
import java.io.PrintWriter
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.file.StandardOpenOption

/**
 * Keeps QTranslate to one running copy per person, and passes a second launch's request to show
 * the window to the copy already running.
 *
 * This used to be a fixed localhost port, and a port belongs to the whole computer. With two people
 * signed in at once, whoever started QTranslate second was turned away, and their launch raised the
 * first person's window in a session they cannot see. The lock is now a file of the person's own,
 * and the running copy listens on any free loopback port and writes that port beside the lock, so a
 * second launch by the same person still reaches it.
 *
 * One person signed in twice (only possible on a Remote Desktop server) still gets one copy: both
 * sessions would read and write the same settings folder.
 */
object SingleInstanceGuard {

    private val lock by lazy { InstanceLock(lockDirectory(), System.getProperty("user.name").orEmpty()) }

    fun tryLock(onFocusRequested: () -> Unit): Boolean = lock.tryLock(onFocusRequested)

    fun release() = lock.release()

    /**
     * On Windows the per-user local application data folder rather than the temporary folder,
     * which disk clean-up empties while QTranslate is running; a deleted lock file could not be
     * opened again by the next launch. Elsewhere the temporary folder, which is per user on macOS,
     * while on Linux the user name in the file name keeps people apart.
     */
    private fun lockDirectory(): File =
        System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }?.let { File(it, "QTranslate") }
            ?: File(System.getProperty("java.io.tmpdir"))
}

/** The lock behind [SingleInstanceGuard] for one person; tests create several to stand in for different people. */
internal class InstanceLock(private val directory: File, userName: String) {

    private val baseName = "qtranslate-" + userName.replace(Regex("[^A-Za-z0-9._-]"), "_")
    private val lockFile = File(directory, "$baseName.lock")
    private val portFile = File(directory, "$baseName.port")

    private var channel: FileChannel? = null
    private var fileLock: FileLock? = null
    @Volatile private var serverSocket: ServerSocket? = null

    fun tryLock(onFocusRequested: () -> Unit): Boolean {
        // Already the running copy, as in the release probe's second call. Asked before opening
        // another channel: on some systems closing any channel to the file drops this lock.
        if (fileLock != null) {
            requestFocus()
            return false
        }
        val channel = try {
            directory.mkdirs()
            FileChannel.open(lockFile.toPath(), StandardOpenOption.CREATE, StandardOpenOption.WRITE)
        } catch (_: IOException) {
            // Without a lock file there is no telling whether a copy is running, and refusing to
            // start would leave the person with no QTranslate at all.
            return true
        }
        val acquired = try {
            channel.tryLock()
        } catch (_: OverlappingFileLockException) {
            null // Held by another lock object in this process, which only the tests do.
        } catch (_: IOException) {
            channel.close()
            return true
        }
        if (acquired == null) {
            channel.close()
            requestFocus()
            return false
        }
        this.channel = channel
        fileLock = acquired
        listen(onFocusRequested)
        return true
    }

    fun release() {
        serverSocket?.close()
        serverSocket = null
        runCatching { fileLock?.release() }
        fileLock = null
        runCatching { channel?.close() }
        channel = null
    }

    private fun listen(onFocusRequested: () -> Unit) {
        val socket = try {
            ServerSocket(0, 1, InetAddress.getLoopbackAddress())
        } catch (_: IOException) {
            return // Still the only copy; a second launch just cannot bring this one forward.
        }
        serverSocket = socket
        runCatching { portFile.writeText(socket.localPort.toString()) }
        Thread {
            while (true) {
                // Checked before each accept, not only after a failure: release() closes
                // this socket from another thread, and accept() on a closed socket throws
                // immediately, which would otherwise spin the loop until the JVM exits.
                val current = serverSocket
                if (current == null || current.isClosed) break
                runCatching {
                    current.accept().use { client ->
                        // A connection that never sends a line must not hold up the next launch.
                        client.soTimeout = CLIENT_TIMEOUT_MS
                        val signal = client.getInputStream().bufferedReader().readLine()
                        if (signal == FOCUS_SIGNAL) onFocusRequested()
                    }
                }
            }
        }.apply { isDaemon = true }.start()
    }

    /**
     * The running copy writes its port just after taking the lock, so a launch that lands in
     * between waits a moment for the port rather than giving up.
     */
    private fun requestFocus() {
        repeat(FOCUS_ATTEMPTS) {
            val port = runCatching { portFile.readText().trim().toInt() }.getOrNull()
            if (port != null && runCatching { sendFocus(port) }.isSuccess) return
            Thread.sleep(FOCUS_RETRY_DELAY_MS)
        }
    }

    private fun sendFocus(port: Int) {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), port), CLIENT_TIMEOUT_MS)
            PrintWriter(socket.getOutputStream(), true).println(FOCUS_SIGNAL)
        }
    }

    private companion object {
        const val FOCUS_SIGNAL = "FOCUS"
        const val CLIENT_TIMEOUT_MS = 2000
        const val FOCUS_ATTEMPTS = 20
        const val FOCUS_RETRY_DELAY_MS = 100L
    }
}
