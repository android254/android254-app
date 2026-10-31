package ke.kotlinke.android254.analytics

private const val KEY_NAME = "posthog.apiKey"

/**
 * Reads the PostHog project key from the text of `posthog.properties`, which
 * `scripts/posthog-key.sh` writes from `POSTHOG_API_KEY` at build time.
 *
 * Returns the trimmed value of the `posthog.apiKey` line, or null when [properties] is null,
 * the line is missing, or its value is blank.
 */
fun posthogApiKey(properties: String?): String? =
    properties
        ?.lineSequence()
        ?.map { it.trim() }
        ?.filter { it.contains('=') }
        ?.map { line -> line.substringBefore('=').trim() to line.substringAfter('=').trim() }
        ?.firstOrNull { (name, _) -> name == KEY_NAME }
        ?.second
        ?.takeIf { it.isNotEmpty() }
