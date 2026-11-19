package ke.kotlinke.android254.feature.jobs.impl.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager

/**
 * Drops the focus that Compose gives a text field on its own, so a touch user doesn't see a caret or the keyboard
 * with nothing tapped. Compose hands focus to the first focusable when the board lays out or the window regains
 * focus, and the search field is that focusable.
 *
 * It clears only focus that this element gained without a press on it, in touch mode. A tap on the field, or
 * keyboard navigation (Tab, where the input mode is Keyboard), keeps its focus. Clearing is scoped to this element:
 * the clear is queued when the element gains focus and cancelled if the focus leaves it before the next frame, so it
 * never drops focus that the user moved to another field in between.
 */
@Composable
internal fun Modifier.clearTouchAutoFocus(): Modifier {
    val focusManager = LocalFocusManager.current
    val inputModeManager = LocalInputModeManager.current
    // Read only in focus and pointer callbacks, so changing them doesn't recompose.
    var pressed by remember { mutableStateOf(false) }
    var autoFocused by remember { mutableStateOf(false) }
    LaunchedEffect(autoFocused) {
        if (autoFocused) {
            withFrameNanos { }
            if (autoFocused) {
                autoFocused = false
                focusManager.clearFocus()
            }
        }
    }
    return this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    // Initial pass sees the press before the field requests focus on it.
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) {
                        pressed = true
                    }
                }
            }
        }.onFocusChanged { state ->
            if (state.hasFocus) {
                autoFocused = !pressed && inputModeManager.inputMode == InputMode.Touch
            } else {
                pressed = false
                autoFocused = false
            }
        }
}
