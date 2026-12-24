package ke.kotlinke.android254.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PostHogKeyTest {
    @Test
    fun `the key is read from the posthog apiKey line`() {
        assertEquals("phc_abc", posthogApiKey("posthog.apiKey=phc_abc"))
    }

    @Test
    fun `the key is found among other lines and trimmed`() {
        assertEquals("phc_abc", posthogApiKey("# note\nposthog.apiKey=  phc_abc  \nother=x\n"))
    }

    @Test
    fun `no key is returned when the input is null or empty or has no key`() {
        assertNull(posthogApiKey(null))
        assertNull(posthogApiKey(""))
        assertNull(posthogApiKey("other=x"))
        assertNull(posthogApiKey("posthog.apiKey="))
    }
}
