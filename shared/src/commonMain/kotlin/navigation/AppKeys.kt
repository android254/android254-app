package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.ListPaneKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import ke.kotlinke.android254.core.navigation.SheetKey
import ke.kotlinke.android254.core.navigation.SupportingPaneKey
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.navigation.savedStateConfigurationOf
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.SessionDetailKey
import ke.kotlinke.android254.feature.events.api.TicketKey
import ke.kotlinke.android254.feature.home.api.HomeKey
import ke.kotlinke.android254.feature.notifications.api.NotificationsKey
import ke.kotlinke.android254.feature.profile.api.EditProfileKey
import ke.kotlinke.android254.feature.profile.api.MentorshipsKey
import ke.kotlinke.android254.feature.profile.api.NotificationSettingsKey
import ke.kotlinke.android254.feature.profile.api.ProfileKey
import ke.kotlinke.android254.feature.profile.api.SettingsKey
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectKey
import ke.kotlinke.android254.feature.talks.api.MyTalksKey
import ke.kotlinke.android254.feature.talks.api.PanelInviteKey
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
import ke.kotlinke.android254.feature.talks.api.TalkDetailsKey
import kotlinx.serialization.Serializable

/**
 * The navigation keys the app shell owns. AppKey holds only placeholder tab roots and app-level non-feature keys.
 * Every feature owns its keys and its [NavKeyRegistration], root included, in the feature's `:api` module. Each
 * subclass must be registered in [appKeyRegistration].
 */
@Serializable
sealed interface AppKey : NavKey

@Serializable data object EventsRoot : AppKey

/** Community's root: the list pane of a list-detail scene, beside an open job's detail from 600dp. */
@Serializable data object CommunityRoot : AppKey, ListPaneKey

@Serializable data class PlaceholderDetail(
    val tab: TopLevelDestination,
    val depth: Int,
) : AppKey

/** A supporting pane beside a tab's root. */
@Serializable data class PlaceholderSupporting(
    val tab: TopLevelDestination,
) : AppKey,
    SupportingPaneKey

/** A bottom sheet over a tab's root. */
@Serializable data class PlaceholderSheet(
    val tab: TopLevelDestination,
) : AppKey,
    SheetKey

/** The debug menu, a bottom sheet that Profile opens in debug builds only. It has no deep link. */
@Serializable data object DebugMenuKey : AppKey, SheetKey

/** The first key of each tab's back stack. */
val appRootKeys: Map<TopLevelDestination, NavKey> =
    mapOf(
        TopLevelDestination.Home to HomeKey,
        TopLevelDestination.Events to EventsRoot,
        TopLevelDestination.Community to CommunityRoot,
        TopLevelDestination.Profile to ProfileKey,
    )

/**
 * Registers [AppKey]'s subclasses for saved state. It covers only the placeholder tab roots and app-level non-feature
 * keys. Features register their own keys from their `:api` module, and `appModule` contributes this registration to
 * Koin under the name "app".
 */
val appKeyRegistration =
    NavKeyRegistration {
        subclass(EventsRoot::class, EventsRoot.serializer())
        subclass(CommunityRoot::class, CommunityRoot.serializer())
        subclass(PlaceholderDetail::class, PlaceholderDetail.serializer())
        subclass(PlaceholderSupporting::class, PlaceholderSupporting.serializer())
        subclass(PlaceholderSheet::class, PlaceholderSheet.serializer())
        subclass(DebugMenuKey::class, DebugMenuKey.serializer())
    }

val appSavedStateConfiguration = savedStateConfigurationOf(listOf(appKeyRegistration))

/** The name reported for a key that has no name yet, such as a feature key that its owner hasn't named. */
const val UNKNOWN_SCREEN_NAME = "Unknown"

/**
 * The stable analytics name for [key]. The names are written out here rather than taken from the class name, because
 * R8 obfuscates class names. Each tab's root is named after the tab, and each placeholder key after its tab and kind.
 */
fun screenName(key: NavKey): String =
    when (key) {
        HomeKey -> "Home"
        EventsRoot -> "Events"
        CommunityRoot -> "Community"
        ProfileKey -> "Profile"
        EditProfileKey -> "EditProfile"
        MentorshipsKey -> "Mentorships"
        SettingsKey -> "Settings"
        NotificationSettingsKey -> "NotificationSettings"
        NotificationsKey -> "Notifications"
        is QuickConnectKey -> "QuickConnect"
        is PlaceholderDetail -> "${key.tab.name}Detail"
        is PlaceholderSupporting -> "${key.tab.name}Supporting"
        is PlaceholderSheet -> "${key.tab.name}Sheet"
        DebugMenuKey -> "DebugMenu"
        is SubmitTalkKey -> "SubmitTalk"
        MyTalksKey -> "MyTalks"
        is PanelInviteKey -> "PanelInvite"
        is TalkDetailsKey -> "TalkDetails"
        is EventDetailKey -> "EventDetail"
        is SessionDetailKey -> "SessionDetail"
        is TicketKey -> "Ticket"
        is CheckInKey -> "CheckIn"
        else -> UNKNOWN_SCREEN_NAME
    }
