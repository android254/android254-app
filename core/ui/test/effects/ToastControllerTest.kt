package ke.kotlinke.android254.core.ui.effects

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ToastControllerTest {
    private val hostState = SnackbarHostState()
    private val controller = ChannelToastController()
    private val errors = mutableListOf<Throwable>()

    private val shown get() = hostState.currentSnackbarData?.visuals?.message

    @Test
    fun `a dismissed handle shows nothing when it was still queued`() =
        runTest {
            controller.show(ToastMessage("first")).dismiss()
            controller.show(ToastMessage("second"))
            backgroundScope.launch { controller.collectInto(hostState) }
            runCurrent()

            assertEquals("second", shown)
        }

    @Test
    fun `dismissing a showing toast takes it off screen and the next one shows`() =
        runTest {
            val first = controller.show(ToastMessage("first"))
            controller.show(ToastMessage("second"))
            backgroundScope.launch { controller.collectInto(hostState) }
            runCurrent()
            assertEquals("first", shown)

            first.dismiss()
            runCurrent()

            assertEquals("second", shown)
        }

    @Test
    fun `pressing the action runs it`() =
        runTest {
            var undone = false
            controller.show(ToastMessage("Deleted", actionLabel = "Undo", onAction = { undone = true }))
            backgroundScope.launch { controller.collectInto(hostState) }
            runCurrent()

            hostState.currentSnackbarData?.performAction()
            runCurrent()

            assertEquals(true, undone)
        }

    @Test
    fun `an action that throws is reported and later toasts still show`() =
        runTest {
            controller.show(ToastMessage("Deleted", actionLabel = "Undo", onAction = { error("boom") }))
            controller.show(ToastMessage("next"))
            backgroundScope.launch { controller.collectInto(hostState, onActionError = { errors += it }) }
            runCurrent()

            hostState.currentSnackbarData?.performAction()
            runCurrent()

            assertEquals(listOf("boom"), errors.map { it.message })
            assertEquals("next", shown)
        }

    @Test
    fun `dismissing screen toasts keeps the app-scoped one showing`() =
        runTest {
            val screen = ScreenToastController(controller)
            val appScoped = screen.showAppScoped(ToastMessage("Draft saved"))
            screen.show(ToastMessage("first screen"))
            screen.show(ToastMessage("second screen"))
            backgroundScope.launch { controller.collectInto(hostState) }
            runCurrent()
            assertEquals("Draft saved", shown)

            screen.dismissScreenToasts()
            runCurrent()
            assertEquals("Draft saved", shown)

            appScoped.dismiss()
            runCurrent()
            assertNull(shown)
        }
}
