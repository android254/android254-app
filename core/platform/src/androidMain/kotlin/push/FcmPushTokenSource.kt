package ke.kotlinke.android254.core.platform.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jetbrains.compose.resources.getString
import kotlin.coroutines.resume

/**
 * Refreshed tokens from [Android254MessagingService]. It is process-wide because Android creates the service itself, so
 * [FcmPushTokenSource] can't be handed it. A token reported while nothing is collecting is dropped.
 */
internal object FcmTokenRefreshes {
    private val mutableTokens = MutableSharedFlow<String>(extraBufferCapacity = 8)

    val tokens: SharedFlow<String> = mutableTokens.asSharedFlow()

    fun publish(token: String) {
        mutableTokens.tryEmit(token)
    }
}

/**
 * FCM's token for this device. On first collection it initialises Firebase from [config] unless the default app already
 * exists, then emits the token and each refresh from [Android254MessagingService]. A failed fetch emits null, and the
 * refreshes still follow.
 */
class FcmPushTokenSource(
    private val context: Context,
    private val config: FirebaseConfig,
) : PushTokenSource {
    override val tokens: Flow<String?> =
        flow {
            emit(fetchToken())
            emitAll(FcmTokenRefreshes.tokens)
        }

    override suspend fun deleteToken(): DomainResult<Boolean> =
        try {
            initialiseFirebase()
            suspendCancellableCoroutine { continuation ->
                FirebaseMessaging.getInstance().deleteToken().addOnCompleteListener { task ->
                    val result =
                        if (task.isSuccessful) {
                            DomainResult.Success(true)
                        } else {
                            DomainResult.Failure(DomainError.Unknown(task.exception?.message))
                        }
                    continuation.resume(result)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            DomainResult.Failure(DomainError.Unknown(e.message))
        }

    private suspend fun fetchToken(): String? =
        try {
            // The channel must exist before a push can arrive, and none can without a token.
            createEventsChannel(context, getString(Android254Strings.PushChannelEvents))
            initialiseFirebase()
            suspendCancellableCoroutine<String?> { continuation ->
                FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                    val token =
                        if (task.isSuccessful) {
                            task.result
                        } else {
                            null
                        }
                    continuation.resume(token)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    private fun initialiseFirebase() {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            return
        }
        val options =
            FirebaseOptions
                .Builder()
                .setApplicationId(config.applicationId)
                .setApiKey(config.apiKey)
                .setProjectId(config.projectId)
                .setGcmSenderId(config.senderId)
                .build()
        FirebaseApp.initializeApp(context, options)
    }
}
