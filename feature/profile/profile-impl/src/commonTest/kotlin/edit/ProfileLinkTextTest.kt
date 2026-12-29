package ke.kotlinke.android254.feature.profile.impl.edit

import ke.kotlinke.android254.core.domain.result.getOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProfileLinkTextTest {
    @Test
    fun `LinkedIn links are accepted in the forms people paste`() {
        listOf(
            "linkedin.com/in/njeri",
            "www.linkedin.com/in/njeri/",
            "https://ke.linkedin.com/in/njeri?trk=share",
            " HTTPS://LinkedIn.com/in/njeri ",
        ).forEach { text ->
            assertEquals("https://www.linkedin.com/in/njeri", linkedinUrl(text).getOrNull(), text)
        }
    }

    @Test
    fun `other sites and look-alikes are not LinkedIn links`() {
        listOf(
            "njeri",
            "linkedin.com/company/njeri",
            "https://evil.com/linkedin.com/in/njeri",
            "https://linkedin.com.evil.com/in/njeri",
            "https://linkedin.com@evil.com/in/njeri",
            "javascript:linkedin.com/in/njeri",
        ).forEach { text ->
            assertNull(linkedinUrl(text).getOrNull(), text)
        }
    }

    @Test
    fun `X accepts a handle or a profile link`() {
        listOf("@njeri_dev", "njeri_dev", "x.com/njeri_dev", "https://twitter.com/njeri_dev/").forEach { text ->
            assertEquals("https://x.com/njeri_dev", xUrl(text).getOrNull(), text)
        }
    }

    @Test
    fun `X rejects other links and long handles`() {
        listOf("https://evil.com/njeri", "a_handle_that_is_too_long", "two words").forEach { text ->
            assertNull(xUrl(text).getOrNull(), text)
        }
    }

    @Test
    fun `a website gets https when it has none`() {
        assertEquals("https://njeri.dev", websiteUrl(" njeri.dev ").getOrNull())
        assertEquals("http://njeri.dev/talks", websiteUrl("http://njeri.dev/talks").getOrNull())
        assertEquals("njeri.dev", websiteText("https://www.njeri.dev/"))
    }

    @Test
    fun `text that isn't a web address is not a website`() {
        listOf("njeri", "two words.dev", "javascript:alert(1)", "https://", "njeri.dev/${"a".repeat(500)}").forEach { text ->
            assertNull(websiteUrl(text).getOrNull(), text)
        }
    }

    @Test
    fun `saved links show in their short form`() {
        assertEquals("linkedin.com/in/njeri", linkedinText("https://www.linkedin.com/in/njeri/"))
        assertEquals("@njeri_dev", xText("https://twitter.com/njeri_dev"))
    }
}
