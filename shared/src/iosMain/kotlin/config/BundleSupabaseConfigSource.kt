package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig

internal class BundleSupabaseConfigSource : SupabaseConfigSource {
    override fun load(): SupabaseConfig? = SupabaseProperties.parse(readBundleResource(SupabaseProperties.FILE_NAME))
}
