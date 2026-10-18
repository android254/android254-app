package ke.kotlinke.android254.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.ui.graphics.Color
import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import ke.kotlinke.android254.core.ui.theme.LightExtendedColors
import kotlin.test.Test
import kotlin.test.assertEquals

class ToastTest {

    private val scheme = LightColorScheme
    private val extended = LightExtendedColors

    @Test
    fun `success badge uses the extended success role`() {
        assertEquals(
            ToastBadgeColors(extended.success, extended.onSuccess),
            ToastTone.Success.badgeColors(scheme, extended),
        )
    }

    @Test
    fun `info badge uses primary`() {
        assertEquals(
            ToastBadgeColors(scheme.primary, scheme.onPrimary),
            ToastTone.Info.badgeColors(scheme, extended),
        )
    }

    @Test
    fun `warning badge uses the extended warning role`() {
        assertEquals(
            ToastBadgeColors(extended.warning, extended.onWarning),
            ToastTone.Warning.badgeColors(scheme, extended),
        )
    }

    @Test
    fun `error badge uses error`() {
        assertEquals(
            ToastBadgeColors(scheme.error, scheme.onError),
            ToastTone.Error.badgeColors(scheme, extended),
        )
    }

    @Test
    fun `celebrate badge is bare, with an inversePrimary icon`() {
        assertEquals(
            ToastBadgeColors(Color.Transparent, scheme.inversePrimary),
            ToastTone.Celebrate.badgeColors(scheme, extended),
        )
    }

    @Test
    fun `each tone has its icon`() {
        assertEquals(Icons.Filled.CheckCircle, ToastTone.Success.icon())
        assertEquals(Icons.Filled.Info, ToastTone.Info.icon())
        assertEquals(Icons.Filled.Warning, ToastTone.Warning.icon())
        assertEquals(Icons.Filled.Clear, ToastTone.Error.icon())
        assertEquals(Icons.Filled.Star, ToastTone.Celebrate.icon())
    }

    @Test
    fun `custom visuals carry their tone`() {
        val visuals = Android254ToastVisuals(message = "Couldn’t connect", tone = ToastTone.Error)
        assertEquals(ToastTone.Error, visuals.toastTone())
    }

    @Test
    fun `plain visuals fall back to the default tone`() {
        assertEquals(ToastTone.Success, PlainVisuals("Draft saved").toastTone())
    }

    /** A plain SnackbarVisuals, as a host would receive from showSnackbar. */
    private class PlainVisuals(override val message: String) : SnackbarVisuals {
        override val actionLabel: String? = null
        override val withDismissAction: Boolean = false
        override val duration: SnackbarDuration = SnackbarDuration.Short
    }
}
