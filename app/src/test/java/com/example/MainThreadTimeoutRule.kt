package com.example

import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Watchdog timeout rule that executes tests directly on the caller thread (required by
 * Robolectric ShadowPausedLooper / ComposeTestRule) while dumping stack traces and
 * interrupting the test thread if execution exceeds [timeoutSeconds].
 */
class MainThreadTimeoutRule(
    private val timeoutSeconds: Long = 45L
) : TestRule {
    override fun apply(base: Statement, description: Description): Statement {
        return object : Statement() {
            override fun evaluate() {
                val testThread = Thread.currentThread()
                val completed = AtomicBoolean(false)
                val timedOut = AtomicBoolean(false)
                val scheduler = Executors.newSingleThreadScheduledExecutor { runnable ->
                    Thread(runnable, "test-timeout-watchdog").apply { isDaemon = true }
                }
                val watchdog = scheduler.schedule({
                    if (!completed.get()) {
                        timedOut.set(true)
                        val trace = testThread.stackTrace.joinToString("\n\tat ")
                        System.err.println(
                            "TIMEOUT WATCHDOG: ${description.className}.${description.methodName} exceeded ${timeoutSeconds}s.\nStack trace:\n\tat $trace"
                        )
                        testThread.interrupt()
                    }
                }, timeoutSeconds, TimeUnit.SECONDS)

                try {
                    base.evaluate()
                    if (timedOut.get()) {
                        throw AssertionError(
                            "Test ${description.methodName} timed out after ${timeoutSeconds}s"
                        )
                    }
                } finally {
                    completed.set(true)
                    watchdog.cancel(true)
                    scheduler.shutdownNow()
                    Thread.interrupted()
                }
            }
        }
    }
}
