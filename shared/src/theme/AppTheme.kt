package ke.kotlinke.android254.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.platform.appearance.SystemAppearance
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.theme.viewmodel.AppThemeViewModel
import ke.kotlinke.android254.theme.viewmodel.isDark
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val viewModel: AppThemeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (!state.loading) {
        val darkTheme = state.theme.isDark(systemIsDark = isSystemInDarkTheme())
        SystemAppearance(darkTheme = darkTheme, followsSystem = state.theme == ThemeDomain.System)
        Android254Theme(darkTheme = darkTheme, content = content)
    }
}
