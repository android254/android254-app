package ke.kotlinke.android254.navigation.push.viewmodel

import androidx.navigation3.runtime.NavKey

data object TappedPushUiState

sealed interface TappedPushEvent

sealed interface TappedPushEffect {
    data class Navigate(
        val key: NavKey,
    ) : TappedPushEffect
}
