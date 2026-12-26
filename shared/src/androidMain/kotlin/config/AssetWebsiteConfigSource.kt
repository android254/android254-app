package ke.kotlinke.android254.config

import android.content.Context

internal class AssetWebsiteConfigSource(
    private val context: Context,
) : WebsiteConfigSource {
    override fun loadUrl(): String? = WebsiteProperties.parse(context.readAsset(WebsiteProperties.FILE_NAME))
}
