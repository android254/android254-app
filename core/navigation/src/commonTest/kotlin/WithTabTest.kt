package ke.kotlinke.android254.core.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals

@Serializable private data object WithTabKey : NavKey

class WithTabTest {
    private val provider: (NavKey) -> NavEntry<NavKey> = { key -> NavEntry(key) {} }

    @Test
    fun `content key is a string so Android can save it`() {
        val entry = provider.withTab(TopLevelDestination.Home)(WithTabKey)

        assertIs<String>(entry.contentKey)
    }

    @Test
    fun `the same key on two tabs gets different content keys`() {
        val home = provider.withTab(TopLevelDestination.Home)(WithTabKey)
        val events = provider.withTab(TopLevelDestination.Events)(WithTabKey)

        assertNotEquals(home.contentKey, events.contentKey)
    }

    @Test
    fun `the entry records its tab`() {
        val entry = provider.withTab(TopLevelDestination.Events)(WithTabKey)

        assertEquals(TopLevelDestination.Events, entry.metadata[TAB_METADATA_KEY])
    }
}
