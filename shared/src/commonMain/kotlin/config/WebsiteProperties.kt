package ke.kotlinke.android254.config

internal object WebsiteProperties {
    const val FILE_NAME = "website.properties"
    private const val URL_KEY = "website.url"

    fun parse(text: String?): String? = parseProperties(text)[URL_KEY]?.trimEnd('/')
}
