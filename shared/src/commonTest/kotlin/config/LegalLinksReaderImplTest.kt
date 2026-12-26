package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.domain.legal.models.LegalLinksDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlin.test.Test
import kotlin.test.assertEquals

class LegalLinksReaderImplTest {
    private val links =
        LegalLinksDomain(
            termsUrl = "https://site.example/terms",
            codeOfConductUrl = "https://site.example/code-of-conduct",
            privacyPolicyUrl = "https://site.example/privacy",
        )

    @Test
    fun `the links point at the website's pages`() {
        assertEquals(DomainResult.Success(links), read("website.url=https://site.example"))
    }

    @Test
    fun `a trailing slash in the address is ignored`() {
        assertEquals(DomainResult.Success(links), read("website.url=https://site.example/\n"))
    }

    @Test
    fun `there are no links without a website address`() {
        val missing = DomainResult.Failure(DomainError.NotFound)

        assertEquals(missing, read(null))
        assertEquals(missing, read("website.url="))
        assertEquals(missing, LegalLinksReaderImpl(websiteConfigSource = null).readLegalLinks())
    }

    private fun read(file: String?): DomainResult<LegalLinksDomain> {
        val source =
            object : WebsiteConfigSource {
                override fun loadUrl(): String? = WebsiteProperties.parse(file)
            }
        return LegalLinksReaderImpl(source).readLegalLinks()
    }
}
