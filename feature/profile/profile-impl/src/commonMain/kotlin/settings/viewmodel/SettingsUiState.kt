package ke.kotlinke.android254.feature.profile.impl.settings.viewmodel

import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain

data class SettingsUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val profile: SettingsProfile? = null,
    val theme: ThemeDomain? = null,
    val homeChapter: SettingsChapter? = null,
    val chapters: List<SettingsChapter> = emptyList(),
    val savingNetwork: Boolean = false,
    val savingChapter: Boolean = false,
    val versionName: String? = null,
    val privacyPolicyUrl: String? = null,
    val sheet: SettingsSheet? = null,
    val confirmDelete: Boolean = false,
    val deleting: Boolean = false,
)

data class SettingsProfile(
    val githubHandle: String,
    val showInNetwork: Boolean,
)

data class SettingsChapter(
    val id: ChapterId,
    val name: String,
)

enum class SettingsSheet {
    Network,
    Theme,
    Chapter,
}

enum class SettingsMessage {
    NetworkFailed,
    ThemeFailed,
    ChapterFailed,
    DeleteFailed,
    ServerFailed,
}

sealed interface SettingsEvent {
    data class SheetOpened(
        val sheet: SettingsSheet,
    ) : SettingsEvent

    data object SheetClosed : SettingsEvent

    data class NetworkPicked(
        val showInNetwork: Boolean,
    ) : SettingsEvent

    data class ThemePicked(
        val theme: ThemeDomain,
    ) : SettingsEvent

    data class ChapterPicked(
        val chapter: SettingsChapter,
    ) : SettingsEvent

    data object PrivacyPolicyClicked : SettingsEvent

    data object DeleteClicked : SettingsEvent

    data object DeleteConfirmed : SettingsEvent

    data object DeleteDismissed : SettingsEvent

    data object RetryClicked : SettingsEvent
}

sealed interface SettingsEffect {
    data class ShowMessage(
        val message: SettingsMessage,
    ) : SettingsEffect

    data class OpenUrl(
        val url: String,
    ) : SettingsEffect
}
