package ke.kotlinke.android254.feature.onboarding.api

import kotlinx.coroutines.flow.Flow

sealed interface AuthCallback {
    data class Code(
        val code: String,
    ) : AuthCallback

    data object AccountExists : AuthCallback

    data class Error(
        val error: String,
    ) : AuthCallback
}

interface AuthCallbackInbox {
    val callbacks: Flow<AuthCallback>

    fun handle(uri: String): Boolean
}
