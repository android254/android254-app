package ke.kotlinke.android254.feature.profile.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.profile.api.EditProfileKey
import ke.kotlinke.android254.feature.profile.api.MentorshipsKey
import ke.kotlinke.android254.feature.profile.api.NotificationSettingsKey
import ke.kotlinke.android254.feature.profile.api.ProfileKey
import ke.kotlinke.android254.feature.profile.api.SettingsKey
import ke.kotlinke.android254.feature.profile.api.profileKeyRegistration
import ke.kotlinke.android254.feature.profile.impl.comingsoon.ComingSoonRoute
import ke.kotlinke.android254.feature.profile.impl.edit.EditProfileRoute
import ke.kotlinke.android254.feature.profile.impl.edit.viewmodel.EditProfileViewModel
import ke.kotlinke.android254.feature.profile.impl.notificationsettings.NotificationSettingsRoute
import ke.kotlinke.android254.feature.profile.impl.notificationsettings.viewmodel.NotificationSettingsViewModel
import ke.kotlinke.android254.feature.profile.impl.profile.ProfileRoute
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileViewModel
import ke.kotlinke.android254.feature.profile.impl.settings.SettingsRoute
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsViewModel
import ke.kotlinke.android254.feature.profile.impl.topics.viewmodel.EditTopicsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val profileModule =
    module {
        navigation<ProfileKey> { ProfileRoute() }
        navigation<EditProfileKey> { EditProfileRoute() }
        navigation<MentorshipsKey> {
            ComingSoonRoute(title = Android254Strings.ProfileMentorships, body = Android254Strings.ProfileMentorshipsSoonBody)
        }
        navigation<SettingsKey> { SettingsRoute() }
        navigation<NotificationSettingsKey> { NotificationSettingsRoute() }
        viewModelOf(::ProfileViewModel)
        viewModelOf(::SettingsViewModel)
        viewModelOf(::NotificationSettingsViewModel)
        viewModelOf(::EditTopicsViewModel)
        viewModelOf(::EditProfileViewModel)
        navKeys("profile", profileKeyRegistration)
    }
