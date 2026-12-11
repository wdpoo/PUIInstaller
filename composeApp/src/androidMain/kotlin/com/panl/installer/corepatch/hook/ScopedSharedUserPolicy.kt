package com.panl.installer.corepatch.hook

import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** Serialize all reconcile calls; never leave a process-global bypass enabled. */
internal class ScopedSharedUserPolicy(
    private val read: () -> Boolean,
    private val write: (Boolean) -> Unit
) {
    private val lock = ReentrantLock()
    private val original = read()

    fun <T> during(enabled: Boolean, body: () -> T): T = lock.withLock {
        val previous = read()
        val target = original || enabled
        try {
            if (previous != target) {
                write(target)
                check(read() == target) { "sharedUser policy write did not take effect" }
            }
            body()
        } finally {
            if (read() != previous) {
                write(previous)
                check(read() == previous) { "sharedUser policy restore did not take effect" }
            }
        }
    }
}
