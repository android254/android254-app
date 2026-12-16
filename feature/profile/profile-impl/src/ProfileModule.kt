package ke.kotlinke.android254.feature.profile.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.profile.api.EditProfileKey
import ke.kotlinke.android254.feature.profile.api.MentorshipsKey
import ke.kotlinke.android254.feature.profile.api.ProfileKey
import ke.kotlinke.android254.feature.profile.api.SettingsKey
import ke.kotlinke.android254.feature.profile.api.profileKeyRegistration
import ke.kotlinke.android254.feature.profile.impl.comingsoon.ComingSoonRoute
import ke.kotlinke.android254.feature.profile.impl.edit.EditProfileRoute
import ke.kotlinke.android254.feature.profile.impl.edit.viewmodel.EditProfileViewModel
import ke.kotlinke.android254.feature.profile.impl.profile.ProfileRoute
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileViewModel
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
        navigation<SettingsKey> {
            ComingSoonRoute(title = Android254Strings.ProfileSettings, body = Android254Strings.ProfileSettingsSoonBody)
        }
        viewModelOf(::ProfileViewModel)
        viewModelOf(::EditTopicsViewModel)
        viewModelOf(::EditProfileViewModel)
        navKeys("profile", profileKeyRegistration)
    }
