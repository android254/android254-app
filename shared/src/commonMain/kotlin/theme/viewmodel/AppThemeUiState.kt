package ke.kotlinke.android254.theme.viewmodel

import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain

data class AppThemeUiState(
    val loading: Boolean = true,
    val theme: ThemeDomain = ThemeDomain.System,
)

sealed interface AppThemeEvent

sealed interface AppThemeEffect

fun ThemeDomain.isDark(systemIsDark: Boolean): Boolean =
    when (this) {
        ThemeDomain.System -> systemIsDark
        ThemeDomain.Light -> false
        ThemeDomain.Dark -> true
    }
