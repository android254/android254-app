package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.legal.LegalLinksReader
import ke.kotlinke.android254.core.domain.legal.models.LegalLinksDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult

class FakeLegalLinksReader(
    private val links: LegalLinksDomain =
        LegalLinksDomain(
            termsUrl = "https://example.com/terms",
            codeOfConductUrl = "https://example.com/code-of-conduct",
            privacyPolicyUrl = "https://example.com/privacy",
        ),
) : LegalLinksReader {
    var failWith: DomainError? = null

    override fun readLegalLinks(): DomainResult<LegalLinksDomain> = failWith?.let { DomainResult.Failure(it) } ?: DomainResult.Success(links)
}
