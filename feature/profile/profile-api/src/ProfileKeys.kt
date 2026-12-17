package ke.kotlinke.android254.feature.profile.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

@Serializable data object ProfileKey : NavKey

@Serializable data object EditProfileKey : NavKey

@Serializable data object MentorshipsKey : NavKey

@Serializable data object SettingsKey : NavKey

@Serializable data object NotificationSettingsKey : NavKey

val profileKeyRegistration =
    NavKeyRegistration {
        subclass(ProfileKey::class, ProfileKey.serializer())
        subclass(EditProfileKey::class, EditProfileKey.serializer())
        subclass(MentorshipsKey::class, MentorshipsKey.serializer())
        subclass(SettingsKey::class, SettingsKey.serializer())
        subclass(NotificationSettingsKey::class, NotificationSettingsKey.serializer())
    }
