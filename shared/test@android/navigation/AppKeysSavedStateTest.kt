package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import kotlinx.serialization.PolymorphicSerializer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AppKeysSavedStateTest {
    private val serializer = PolymorphicSerializer(NavKey::class)
    private val keys: List<NavKey> =
        listOf(
            HomeRoot,
            EventsRoot,
            CommunityRoot,
            ProfileRoot,
            PlaceholderDetail(TopLevelDestination.Events, 2),
            PlaceholderItem(TopLevelDestination.Events, 3),
            PlaceholderSupporting(TopLevelDestination.Community),
            PlaceholderSheet(TopLevelDestination.Profile),
        )

    @Test
    fun `every app key round trips through saved state`() {
        keys.forEach { key ->
            val saved = encodeToSavedState(serializer, key, appSavedStateConfiguration)
            assertEquals(key, decodeFromSavedState(serializer, saved, appSavedStateConfiguration))
        }
    }
}
