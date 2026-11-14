package ke.kotlinke.android254.core.data.support

/**
 * A compact dump of every live thread: its name, its state and the top frames of its stack. [awaitUntil] appends it to
 * a timeout failure. Platform-specific because `Thread.getAllStackTraces()` is JVM-only.
 */
expect fun threadDump(): String
