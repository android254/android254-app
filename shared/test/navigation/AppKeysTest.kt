package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class AppKeysTest {
    private val json = Json { serializersModule = appSavedStateConfiguration.serializersModule }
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
            DebugMenuKey,
        )

    @Test
    fun `every app key round trips through json as a nav key`() {
        keys.forEach { key ->
            val encoded = json.encodeToString(serializer, key)
            assertEquals(key, json.decodeFromString(serializer, encoded))
        }
    }

    @Test
    fun `debug menu key is named DebugMenu`() {
        assertEquals("DebugMenu", screenName(DebugMenuKey))
    }
}
