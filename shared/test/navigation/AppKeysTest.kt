package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.navigation.savedStateConfigurationOf
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.checkin.api.checkInKeyRegistration
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.SessionDetailKey
import ke.kotlinke.android254.feature.events.api.TicketKey
import ke.kotlinke.android254.feature.events.api.eventsKeyRegistration
import ke.kotlinke.android254.feature.notifications.api.NotificationsKey
import ke.kotlinke.android254.feature.notifications.api.notificationsKeyRegistration
import ke.kotlinke.android254.feature.profile.api.EditProfileKey
import ke.kotlinke.android254.feature.profile.api.MentorshipsKey
import ke.kotlinke.android254.feature.profile.api.NotificationSettingsKey
import ke.kotlinke.android254.feature.profile.api.ProfileKey
import ke.kotlinke.android254.feature.profile.api.SettingsKey
import ke.kotlinke.android254.feature.profile.api.profileKeyRegistration
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class AppKeysTest {
    private val json =
        Json {
            serializersModule =
                savedStateConfigurationOf(
                    listOf(appKeyRegistration, eventsKeyRegistration, notificationsKeyRegistration, profileKeyRegistration, checkInKeyRegistration),
                ).serializersModule
        }
    private val serializer = PolymorphicSerializer(NavKey::class)
    private val keys: List<NavKey> =
        listOf(
            EventsRoot,
            CommunityRoot,
            NotificationsKey,
            ProfileKey,
            EditProfileKey,
            MentorshipsKey,
            SettingsKey,
            NotificationSettingsKey,
            PlaceholderDetail(TopLevelDestination.Events, 2),
            EventDetailKey("evt_2701"),
            SessionDetailKey("ses_next_opening"),
            TicketKey("evt_2701"),
            CheckInKey("evt_2701"),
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
    fun `session detail key is named SessionDetail`() {
        assertEquals("SessionDetail", screenName(SessionDetailKey("ses_next_opening")))
    }

    @Test
    fun `ticket key is named Ticket`() {
        assertEquals("Ticket", screenName(TicketKey("evt_2701")))
    }

    @Test
    fun `check in key is named CheckIn`() {
        assertEquals("CheckIn", screenName(CheckInKey("evt_2701")))
    }

    @Test
    fun `event detail key is named EventDetail`() {
        assertEquals("EventDetail", screenName(EventDetailKey("evt_2701")))
    }

    @Test
    fun `notifications key is named Notifications`() {
        assertEquals("Notifications", screenName(NotificationsKey))
    }

    @Test
    fun `profile keys are named after their screens`() {
        assertEquals(
            listOf("Profile", "EditProfile", "Mentorships", "Settings", "NotificationSettings"),
            listOf(ProfileKey, EditProfileKey, MentorshipsKey, SettingsKey, NotificationSettingsKey).map(::screenName),
        )
    }

    @Test
    fun `debug menu key is named DebugMenu`() {
        assertEquals("DebugMenu", screenName(DebugMenuKey))
    }
}
