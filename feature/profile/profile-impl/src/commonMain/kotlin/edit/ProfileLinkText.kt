package ke.kotlinke.android254.feature.profile.impl.edit

import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult

private const val MAX_SLUG_LENGTH = 100
private val LINKEDIN = Regex("""^(?:https?://)?(?:[a-z]{2,3}\.)?linkedin\.com/in/([^/?#\s@:]+)/?(?:[?#]\S*)?$""", RegexOption.IGNORE_CASE)
private val X_LINK = Regex("""^(?:https?://)?(?:www\.|mobile\.)?(?:x|twitter)\.com/@?([A-Za-z0-9_]{1,15})/?(?:[?#]\S*)?$""", RegexOption.IGNORE_CASE)
private val X_HANDLE = Regex("""^@?([A-Za-z0-9_]{1,15})$""")
private const val MAX_WEBSITE_LENGTH = 500
private val WEBSITE = Regex("""^https?://[^\s/]+\.[^\s/]+(/\S*)?$""", RegexOption.IGNORE_CASE)
private val HAS_SCHEME = Regex("""^https?://""", RegexOption.IGNORE_CASE)
private val SCHEME = Regex("""^https?://(?:www\.)?""", RegexOption.IGNORE_CASE)

internal fun linkedinUrl(text: String): DomainResult<String> {
    val slug = LINKEDIN.find(text.trim())?.groupValues?.get(1)
    return if (slug != null && slug.length <= MAX_SLUG_LENGTH) {
        DomainResult.Success("https://www.linkedin.com/in/$slug")
    } else {
        DomainResult.Failure(DomainError.Validation(field = ProfileLinkType.LinkedIn.name, reason = "Not a LinkedIn profile link."))
    }
}

internal fun xUrl(text: String): DomainResult<String> {
    val value = text.trim()
    val handle = (X_HANDLE.find(value) ?: X_LINK.find(value))?.groupValues?.get(1)
    return if (handle != null) {
        DomainResult.Success("https://x.com/$handle")
    } else {
        DomainResult.Failure(DomainError.Validation(field = ProfileLinkType.X.name, reason = "Not an X handle."))
    }
}

internal fun websiteUrl(text: String): DomainResult<String> {
    val value = text.trim()
    val url =
        when {
            HAS_SCHEME.containsMatchIn(value) -> value
            else -> "https://$value"
        }
    return if (WEBSITE.matches(url) && url.length <= MAX_WEBSITE_LENGTH) {
        DomainResult.Success(url)
    } else {
        DomainResult.Failure(DomainError.Validation(field = ProfileLinkType.Website.name, reason = "Not a web address."))
    }
}

internal fun websiteText(url: String): String = url.replace(SCHEME, "").removeSuffix("/")

internal fun linkedinText(url: String): String = url.replace(SCHEME, "").removeSuffix("/")

internal fun xText(url: String): String =
    X_LINK
        .find(url)
        ?.groupValues
        ?.get(1)
        ?.let { "@$it" } ?: url.replace(SCHEME, "")
