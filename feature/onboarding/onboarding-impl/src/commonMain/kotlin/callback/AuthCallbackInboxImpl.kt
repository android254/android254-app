package ke.kotlinke.android254.feature.onboarding.impl.callback

import ke.kotlinke.android254.feature.onboarding.api.AuthCallback
import ke.kotlinke.android254.feature.onboarding.api.AuthCallbackInbox
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

internal class AuthCallbackInboxImpl : AuthCallbackInbox {
    private val channel = Channel<AuthCallback>(Channel.BUFFERED)

    override val callbacks: Flow<AuthCallback> = channel.receiveAsFlow()

    override fun handle(uri: String): Boolean {
        val callback = parse(uri) ?: return false
        channel.trySend(callback)
        return true
    }

    private fun parse(uri: String): AuthCallback? {
        if (!uri.startsWith(CALLBACK_PREFIX)) {
            return null
        }
        val rest = uri.removePrefix(CALLBACK_PREFIX)
        if (rest.isNotEmpty() && rest.first() !in "/?#") {
            return null
        }
        val params =
            rest
                .split('?', '#', '&')
                .filter { it.contains('=') }
                .associate { it.substringBefore('=') to it.substringAfter('=') }
        val code = params[CODE]?.takeIf { it.isNotBlank() }
        val error = params[ERROR]?.takeIf { it.isNotBlank() }
        return when {
            code != null -> AuthCallback.Code(code)
            params[ERROR_CODE] in ACCOUNT_EXISTS_CODES -> AuthCallback.AccountExists
            error != null -> AuthCallback.Error(error)
            else -> AuthCallback.Error(MISSING_CODE)
        }
    }

    private companion object {
        const val CALLBACK_PREFIX = "android254://auth/callback"
        const val CODE = "code"
        const val ERROR = "error"
        const val ERROR_CODE = "error_code"
        val ACCOUNT_EXISTS_CODES = setOf("identity_already_exists", "email_exists")
        const val MISSING_CODE = "missing_code"
    }
}
