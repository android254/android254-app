package ke.kotlinke.android254.config

internal class BundleWebsiteConfigSource : WebsiteConfigSource {
    override fun loadUrl(): String? = WebsiteProperties.parse(readBundleResource(WebsiteProperties.FILE_NAME))
}
