package ke.kotlinke.android254.core.domain.legal

import ke.kotlinke.android254.core.domain.legal.models.LegalLinksDomain
import ke.kotlinke.android254.core.domain.result.DomainResult

interface LegalLinksReader {
    fun readLegalLinks(): DomainResult<LegalLinksDomain>
}
