package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.navigation.savedStateConfigurationOf
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.eventsKeyRegistration
import ke.kotlinke.android254.feature.profile.api.ProfileKey
import ke.kotlinke.android254.feature.profile.api.profileKeyRegistration
import kotlinx.serialization.PolymorphicSerializer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppKeysSavedStateTest {
    private val serializer = PolymorphicSerializer(NavKey::class)
    private val savedStateConfiguration = savedStateConfigurationOf(listOf(appKeyRegistration, eventsKeyRegistration, profileKeyRegistration))
    private val keys: List<NavKey> =
        listOf(
            EventsRoot,
            CommunityRoot,
            ProfileKey,
            PlaceholderDetail(TopLevelDestination.Events, 2),
            EventDetailKey("evt_2701"),
            PlaceholderSupporting(TopLevelDestination.Community),
            PlaceholderSheet(TopLevelDestination.Profile),
        )

    @Test
    fun `every app key round trips through saved state`() {
        keys.forEach { key ->
            val saved = encodeToSavedState(serializer, key, savedStateConfiguration)
            assertEquals(key, decodeFromSavedState(serializer, saved, savedStateConfiguration))
        }
    }
}
