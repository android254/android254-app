package ke.kotlinke.android254.core.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import ke.kotlinke.android254.core.ui.theme.BrandColorsDefault
import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import ke.kotlinke.android254.core.ui.theme.LightExtendedColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun `celebrate badge colour is left to its gradient and the brand's on-gradient icon`() {
        assertEquals(
            ToastBadgeColors(Color.Transparent, BrandColorsDefault.onGradient),
            ToastTone.Celebrate.badgeColors(scheme, extended),
        )
    }

    @Test
    fun `success and celebrate confirm but error rejects and info and warning are silent`() {
        assertEquals(HapticFeedbackType.Confirm, ToastTone.Success.haptic())
        assertEquals(HapticFeedbackType.Confirm, ToastTone.Celebrate.haptic())
        assertEquals(HapticFeedbackType.Reject, ToastTone.Error.haptic())
        assertNull(ToastTone.Info.haptic())
        assertNull(ToastTone.Warning.haptic())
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

    @Test
    fun `success lasts four seconds without an action`() {
        assertEquals(4000L, ToastTone.Success.defaultDuration(hasAction = false))
    }

    @Test
    fun `success lasts four seconds with an action`() {
        assertEquals(4000L, ToastTone.Success.defaultDuration(hasAction = true))
    }

    @Test
    fun `info lasts four seconds without an action`() {
        assertEquals(4000L, ToastTone.Info.defaultDuration(hasAction = false))
    }

    @Test
    fun `info lasts four seconds with an action`() {
        assertEquals(4000L, ToastTone.Info.defaultDuration(hasAction = true))
    }

    @Test
    fun `warning lasts six seconds without an action`() {
        assertEquals(6000L, ToastTone.Warning.defaultDuration(hasAction = false))
    }

    @Test
    fun `warning lasts six seconds with an action`() {
        assertEquals(6000L, ToastTone.Warning.defaultDuration(hasAction = true))
    }

    @Test
    fun `error lasts six seconds without an action`() {
        assertEquals(6000L, ToastTone.Error.defaultDuration(hasAction = false))
    }

    @Test
    fun `error lasts six seconds with an action`() {
        assertEquals(6000L, ToastTone.Error.defaultDuration(hasAction = true))
    }

    @Test
    fun `celebrate lasts four seconds without an action`() {
        assertEquals(4000L, ToastTone.Celebrate.defaultDuration(hasAction = false))
    }

    @Test
    fun `celebrate lasts four seconds with an action`() {
        assertEquals(4000L, ToastTone.Celebrate.defaultDuration(hasAction = true))
    }

    @Test
    fun `visuals take their tone's default duration`() {
        val visuals = Android254ToastVisuals(message = "Couldn’t connect", tone = ToastTone.Error)
        assertEquals(6000L, visuals.durationMillis)
    }

    @Test
    fun `visuals keep an explicit duration`() {
        val visuals = Android254ToastVisuals(message = "Draft saved", tone = ToastTone.Error, durationMillis = 2000L)
        assertEquals(2000L, visuals.durationMillis)
    }

    @Test
    fun `an action stacks below the message at 1_5 and 2_0 font scale`() {
        assertTrue(stacksToastAction(hasAction = true, fontScale = 1.5f))
        assertTrue(stacksToastAction(hasAction = true, fontScale = 2f))
    }

    @Test
    fun `an action stays beside the message at 1_0 and 1_3 font scale`() {
        assertFalse(stacksToastAction(hasAction = true, fontScale = 1f))
        assertFalse(stacksToastAction(hasAction = true, fontScale = 1.3f))
    }

    @Test
    fun `a toast without an action never stacks`() {
        assertFalse(stacksToastAction(hasAction = false, fontScale = 1f))
        assertFalse(stacksToastAction(hasAction = false, fontScale = 2f))
    }

    /** A plain SnackbarVisuals, as a host would receive from showSnackbar. */
    private class PlainVisuals(
        override val message: String,
    ) : SnackbarVisuals {
        override val actionLabel: String? = null
        override val withDismissAction: Boolean = false
        override val duration: SnackbarDuration = SnackbarDuration.Short
    }
}
