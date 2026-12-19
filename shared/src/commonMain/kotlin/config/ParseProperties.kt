package ke.kotlinke.android254.config

internal fun parseProperties(text: String?): Map<String, String> =
    text
        .orEmpty()
        .lineSequence()
        .map { it.trim() }
        .filter { it.contains('=') && !it.startsWith('#') }
        .map { line -> line.substringBefore('=').trim() to line.substringAfter('=').trim() }
        .filter { (_, value) -> value.isNotEmpty() }
        .toMap()
