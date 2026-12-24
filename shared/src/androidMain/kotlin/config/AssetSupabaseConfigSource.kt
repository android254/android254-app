package ke.kotlinke.android254.config

import android.content.Context
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig

internal class AssetSupabaseConfigSource(
    private val context: Context,
) : SupabaseConfigSource {
    override fun load(): SupabaseConfig? = SupabaseProperties.parse(context.readAsset(SupabaseProperties.FILE_NAME))
}
