package com.github.ahatem.qtranslate.app

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import java.lang.management.ManagementFactory

/**
 * Waits for [load] for as long as it keeps making progress. Gives up, cancelling it and returning
 * null, once it has made none for [stallTimeoutMs], or after [limitMs] in all.
 *
 * Startup used to give the settings read a flat five seconds. The read itself is quick, but the
 * first one in a process is not: the JVM first loads the six hundred or so classes behind it
 * (DataStore, serialization), and at sign-in, or just after an installation while the virus scanner
 * reads the new files, the processor is shared with everything else starting up. On a test machine
 * that took 6.4 seconds against 1.25 on an idle one, and QTranslate started with default settings
 * and a warning although nothing was wrong. The limit exists for a read that hangs, and a hung read
 * loads no classes, so progress decides instead of the clock.
 *
 * @param progress a count that grows while the work is moving; by default the classes loaded.
 */
internal suspend fun <T> awaitWhileProgressing(
    stallTimeoutMs: Long,
    limitMs: Long,
    pollIntervalMs: Long = 250,
    progress: () -> Long = { ManagementFactory.getClassLoadingMXBean().totalLoadedClassCount },
    load: suspend () -> T
): T? = coroutineScope {
    val work = async { load() }
    var lastProgress = progress()
    var idleMs = 0L
    var waitedMs = 0L
    while (withTimeoutOrNull(pollIntervalMs) { work.join() } == null) {
        waitedMs += pollIntervalMs
        val current = progress()
        idleMs = if (current != lastProgress) 0 else idleMs + pollIntervalMs
        lastProgress = current
        if (idleMs >= stallTimeoutMs || waitedMs >= limitMs) {
            work.cancel()
            return@coroutineScope null
        }
    }
    work.await()
}
