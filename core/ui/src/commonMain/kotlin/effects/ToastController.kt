package ke.kotlinke.android254.core.ui.effects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import ke.kotlinke.android254.core.ui.components.Android254ToastHost
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ToastPlacement
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.components.showToast
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * A toast to show: what [showToast] takes, plus [onAction], which runs when the action is pressed.
 *
 * Send it through [rememberToastController]. A toast sent with [ScreenToastController.show] goes away when the screen
 * does, so its action may use the screen. One sent with [ScreenToastController.showAppScoped] outlives the screen, and
 * so does its [onAction], which may capture only ids and app-scoped functions, never a ViewModel, a navigator or the
 * screen's state.
 */
data class ToastMessage(
    val message: String,
    val tone: ToastTone = ToastTone.Success,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val durationMillis: Long? = null,
)

/**
 * Dismisses the toast it came from. Before it shows, it never will; while it shows, it goes away. Call it on the main
 * thread.
 */
class ToastHandle internal constructor() {
    internal var dismissed = false
        private set
    private var showing: Job? = null

    internal fun attach(job: Job) {
        showing = job
    }

    /** Takes the toast off screen, or stops it from showing if it is still queued. Calling it again does nothing more. */
    fun dismiss() {
        dismissed = true
        showing?.cancel()
    }
}

/**
 * Sends toasts to the one host owned by [ToastProvider]. [show] never suspends, so a caller can show a toast and
 * navigate in the next line: the toast lives in the host, not in the caller's scope, so leaving the screen does not
 * dismiss it.
 */
@Stable
interface ToastController {
    /** Queues [toast] for the host and returns a handle that can dismiss it. */
    fun show(toast: ToastMessage): ToastHandle

    /** A controller with no host. Every toast sent to it is dropped, which previews and tests rely on. */
    object None : ToastController {
        override fun show(toast: ToastMessage): ToastHandle = ToastHandle().also { it.dismiss() }
    }
}

/**
 * The controller of the nearest [ToastProvider]. Outside one, toasts are dropped. This is plumbing: a Route gets its
 * controller from [rememberToastController], which ties its toasts to the screen.
 */
val LocalToastController = compositionLocalOf<ToastController> { ToastController.None }

/** Queues toasts in a channel, so one sent before the host is collecting isn't lost. */
internal class ChannelToastController : ToastController {
    private class Entry(
        val toast: ToastMessage,
        val handle: ToastHandle,
    )

    private val channel = Channel<Entry>(Channel.UNLIMITED)

    override fun show(toast: ToastMessage): ToastHandle {
        val handle = ToastHandle()
        channel.trySend(Entry(toast, handle))
        return handle
    }

    /**
     * Shows queued toasts one after another, skipping any already dismissed. A failing action is passed to
     * [onActionError] and doesn't stop the toasts after it. Runs in the provider's scope, so it outlives every screen.
     */
    suspend fun collectInto(
        hostState: SnackbarHostState,
        onActionError: (Throwable) -> Unit = {},
    ) {
        for (entry in channel) {
            if (entry.handle.dismissed) {
                continue
            }
            val toast = entry.toast
            val result =
                coroutineScope {
                    val showing =
                        async {
                            hostState.showToast(
                                message = toast.message,
                                tone = toast.tone,
                                actionLabel = toast.actionLabel,
                                durationMillis = toast.durationMillis,
                            )
                        }
                    entry.handle.attach(showing)
                    try {
                        showing.await()
                    } catch (e: CancellationException) {
                        // Only the handle cancelled it if this scope is still active. Otherwise we are being cancelled.
                        ensureActive()
                        null
                    }
                }
            if (result == SnackbarResult.ActionPerformed) {
                try {
                    toast.onAction?.invoke()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    onActionError(e)
                }
            }
        }
    }
}

/**
 * Owns the one toast host and provides [LocalToastController]. Put it above the navigation display, so the host stays
 * composed while screens come and go and a toast survives the navigation that follows it.
 *
 * Toasts show only while the app is started. One queued while it's in the background waits there, and one on screen
 * when the app stops is dismissed. [onActionError] gets anything a toast's action throws, so wire it to crash reporting.
 *
 * @param modifier Applied to the box that holds [content] and the host.
 * @param placement Where the host shows toasts, at the top or bottom of the screen.
 * @param onActionError Receives an exception thrown by a toast's action. The next toast still shows.
 * @param content The app's UI, drawn under the host.
 */
@Composable
fun ToastProvider(
    modifier: Modifier = Modifier,
    placement: ToastPlacement = ToastPlacement.Top,
    onActionError: (Throwable) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val hostState = remember { SnackbarHostState() }
    val controller = remember { ChannelToastController() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnActionError by rememberUpdatedState(onActionError)
    LaunchedEffect(controller, hostState, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            withContext(Dispatchers.Main.immediate) {
                controller.collectInto(hostState, onActionError = { currentOnActionError(it) })
            }
        }
    }
    CompositionLocalProvider(LocalToastController provides controller) {
        Box(modifier) {
            content()
            Android254ToastHost(
                hostState = hostState,
                modifier =
                    Modifier.align(
                        when (placement) {
                            ToastPlacement.Top -> Alignment.TopCenter
                            ToastPlacement.Bottom -> Alignment.BottomCenter
                        },
                    ),
                placement = placement,
            )
        }
    }
}

/**
 * The toast controller a Route uses. Its [ScreenToastController.show] toasts belong to the screen and are dismissed
 * when it leaves composition. Use [ScreenToastController.showAppScoped] for a toast that must outlive the screen.
 */
@Composable
fun rememberToastController(): ScreenToastController {
    val parent = LocalToastController.current
    val controller = remember(parent) { ScreenToastController(parent) }
    DisposableEffect(controller) { onDispose { controller.dismissScreenToasts() } }
    return controller
}

/** Sends toasts to the app's one host, on behalf of one screen. Get it from [rememberToastController]. */
@Stable
class ScreenToastController internal constructor(
    private val parent: ToastController,
) {
    private val screenToasts = mutableListOf<ToastHandle>()

    /**
     * Shows a toast that belongs to this screen: it's dismissed, or skipped if still queued, when the screen leaves
     * composition. Its action may use the screen, such as "Retry". A toast that must stay up after a navigation, such
     * as "Draft saved", goes through [showAppScoped].
     */
    fun show(toast: ToastMessage): ToastHandle = parent.show(toast).also { screenToasts += it }

    /**
     * Shows a toast that outlives this screen, such as a success toast sent just before navigating, or one with an
     * "Undo". Its action can run after the screen is gone, so it may capture only ids and app-scoped functions. Never
     * capture a ViewModel, a navigator or the screen's state.
     */
    fun showAppScoped(toast: ToastMessage): ToastHandle = parent.show(toast)

    internal fun dismissScreenToasts() {
        screenToasts.forEach { it.dismiss() }
        screenToasts.clear()
    }
}

private enum class PreviewScreen { Home, Detail }

private enum class PreviewSaveEffect { Saved }

/**
 * Two fake screens under one [ToastProvider]. "Save and go back" on Detail sends an effect, and Detail's Route turns it
 * into an app-scoped toast and then a navigation. Detail's effects are dropped with it on the pop, like a cleared
 * ViewModel's, and the toast stays up over Home. Meant for interactive mode.
 */
@Android254ScreenPreviews
@Composable
private fun ToastProviderInteractivePreview() {
    ScreenPreviewWrapper {
        ToastProvider {
            var screen by remember { mutableStateOf(PreviewScreen.Home) }
            Column(
                modifier = Modifier.fillMaxSize().padding(Android254Theme.spacing.screenMargin),
                verticalArrangement = Arrangement.Center,
            ) {
                when (screen) {
                    PreviewScreen.Home -> {
                        Text(
                            text = "Home",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Button(text = "Open detail", onClick = { screen = PreviewScreen.Detail })
                    }

                    PreviewScreen.Detail -> {
                        val effects = remember { Effects<PreviewSaveEffect>() }
                        val toasts = rememberToastController()
                        CollectEffects(effects) { effect ->
                            when (effect) {
                                PreviewSaveEffect.Saved -> {
                                    toasts.showAppScoped(ToastMessage("Draft saved", actionLabel = "Undo"))
                                    screen = PreviewScreen.Home
                                }
                            }
                        }
                        Text(
                            text = "Detail",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Button(text = "Save and go back", onClick = { effects.send(PreviewSaveEffect.Saved) })
                    }
                }
            }
        }
    }
}
