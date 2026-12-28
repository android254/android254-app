package ke.kotlinke.android254.core.data.support

private const val MAX_FRAMES = 12

actual fun threadDump(): String =
    Thread
        .getAllStackTraces()
        .entries
        .sortedBy { it.key.name }
        .joinToString(separator = "\n") { (thread, frames) ->
            buildString {
                append("\"${thread.name}\" ${thread.state}")
                frames.take(MAX_FRAMES).forEach { append("\n    at ").append(it) }
                if (frames.size > MAX_FRAMES) {
                    append("\n    ... ${frames.size - MAX_FRAMES} more")
                }
            }
        }
