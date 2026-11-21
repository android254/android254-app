package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig

interface SupabaseConfigSource {
    fun load(): SupabaseConfig?
}
