package ke.kotlinke.android254.config

import android.content.Context
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import java.io.IOException

internal class AssetSupabaseConfigSource(
    private val context: Context,
) : SupabaseConfigSource {
    override fun load(): SupabaseConfig? = SupabaseProperties.parse(readAsset())

    private fun readAsset(): String? =
        try {
            context.assets
                .open(SupabaseProperties.FILE_NAME)
                .bufferedReader()
                .use { it.readText() }
        } catch (error: IOException) {
            // Builds without scripts/supabase-key.sh have no asset.
            null
        }
}
