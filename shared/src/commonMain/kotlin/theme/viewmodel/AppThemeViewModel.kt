package ke.kotlinke.android254.theme.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.theme.ThemeRepository
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.launch

class AppThemeViewModel(
    private val themeRepository: ThemeRepository,
) : Android254ViewModel<AppThemeUiState, AppThemeEvent, AppThemeEffect>(AppThemeUiState()) {
    init {
        viewModelScope.launch {
            themeRepository.theme.collect { theme -> setState { copy(loading = false, theme = theme) } }
        }
    }

    override fun onEvent(event: AppThemeEvent) = Unit
}
