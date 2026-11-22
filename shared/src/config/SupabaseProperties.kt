package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig

internal object SupabaseProperties {
    const val FILE_NAME = "supabase.properties"
    private const val URL_KEY = "supabase.url"
    private const val PUBLISHABLE_KEY_KEY = "supabase.publishableKey"

    fun parse(text: String?): SupabaseConfig? {
        val values =
            text
                ?.lineSequence()
                ?.map { it.trim() }
                ?.filter { it.contains('=') && !it.startsWith('#') }
                ?.associate { line -> line.substringBefore('=').trim() to line.substringAfter('=').trim() }
                ?: return null
        val url = values[URL_KEY]?.takeIf { it.isNotEmpty() } ?: return null
        val publishableKey = values[PUBLISHABLE_KEY_KEY]?.takeIf { it.isNotEmpty() } ?: return null
        return SupabaseConfig(url = url, publishableKey = publishableKey)
    }
}
