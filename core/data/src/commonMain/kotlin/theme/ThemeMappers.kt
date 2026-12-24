package ke.kotlinke.android254.core.data.theme

import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.local.preferences.ThemePreference

internal fun ThemePreference.toDomain(): ThemeDomain =
    when (this) {
        ThemePreference.System -> ThemeDomain.System
        ThemePreference.Light -> ThemeDomain.Light
        ThemePreference.Dark -> ThemeDomain.Dark
    }

internal fun ThemeDomain.toPreference(): ThemePreference =
    when (this) {
        ThemeDomain.System -> ThemePreference.System
        ThemeDomain.Light -> ThemePreference.Light
        ThemeDomain.Dark -> ThemePreference.Dark
    }
