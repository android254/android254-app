package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSBundle
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile

internal class BundleSupabaseConfigSource : SupabaseConfigSource {
    override fun load(): SupabaseConfig? = SupabaseProperties.parse(readResource())

    // Builds without scripts/supabase-key.sh have no resource, so the path is null.
    @OptIn(ExperimentalForeignApi::class)
    private fun readResource(): String? {
        val name = SupabaseProperties.FILE_NAME
        val path = NSBundle.mainBundle.pathForResource(name.substringBeforeLast('.'), ofType = name.substringAfterLast('.')) ?: return null
        return NSString.stringWithContentsOfFile(path, encoding = NSUTF8StringEncoding, error = null)
    }
}
