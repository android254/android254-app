package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig

internal object SupabaseProperties {
    const val FILE_NAME = "supabase.properties"
    private const val URL_KEY = "supabase.url"
    private const val PUBLISHABLE_KEY_KEY = "supabase.publishableKey"

    fun parse(text: String?): SupabaseConfig? {
        val values = parseProperties(text)
        return SupabaseConfig(
            url = values[URL_KEY] ?: return null,
            publishableKey = values[PUBLISHABLE_KEY_KEY] ?: return null,
        )
    }
}
