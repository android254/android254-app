package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig

interface SupabaseConfigSource {
    fun load(): SupabaseConfig?
}

// Used until a platform reads supabase.properties (iOS for now).
internal class EmptySupabaseConfigSource : SupabaseConfigSource {
    override fun load(): SupabaseConfig? = null
}
