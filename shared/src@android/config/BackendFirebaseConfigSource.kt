package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.platform.push.FirebaseConfig
import ke.kotlinke.android254.core.platform.push.FirebaseConfigSource
import ke.kotlinke.android254.di.BackendConfig

internal class BackendFirebaseConfigSource(
    private val supabaseConfig: SupabaseConfig,
) : FirebaseConfigSource {
    override fun load(): FirebaseConfig? = BackendConfig.firebaseConfig(supabaseConfig.url)
}
