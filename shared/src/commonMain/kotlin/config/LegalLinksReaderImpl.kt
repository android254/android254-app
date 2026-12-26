package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.domain.legal.LegalLinksReader
import ke.kotlinke.android254.core.domain.legal.models.LegalLinksDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult

internal class LegalLinksReaderImpl(
    private val websiteConfigSource: WebsiteConfigSource?,
) : LegalLinksReader {
    override fun readLegalLinks(): DomainResult<LegalLinksDomain> {
        val url = websiteConfigSource?.loadUrl() ?: return DomainResult.Failure(DomainError.NotFound)
        return DomainResult.Success(
            LegalLinksDomain(
                termsUrl = "$url/terms",
                codeOfConductUrl = "$url/code-of-conduct",
                privacyPolicyUrl = "$url/privacy",
            ),
        )
    }
}
