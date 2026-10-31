package ke.kotlinke.android254.core.ui.resources

import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.components.icon
import kotlin.test.Test
import kotlin.test.assertEquals

class Android254IconsTest {
    @Test
    fun `each state message type has its icon`() {
        assertEquals(Android254Icons.Event, StateMessageType.Empty.icon())
        assertEquals(Android254Icons.Warning, StateMessageType.Error.icon())
        assertEquals(Android254Icons.Info, StateMessageType.Offline.icon())
    }

    @Test
    fun `each inline note tone has its icon`() {
        assertEquals(Android254Icons.Info, InlineNoteTone.Neutral.icon())
        assertEquals(Android254Icons.Info, InlineNoteTone.Info.icon())
        assertEquals(Android254Icons.CheckCircle, InlineNoteTone.Success.icon())
        assertEquals(Android254Icons.Warning, InlineNoteTone.Warning.icon())
        assertEquals(Android254Icons.Error, InlineNoteTone.Error.icon())
    }

    @Test
    fun `each toast tone has its icon`() {
        assertEquals(Android254Icons.CheckCircle, ToastTone.Success.icon())
        assertEquals(Android254Icons.Info, ToastTone.Info.icon())
        assertEquals(Android254Icons.Warning, ToastTone.Warning.icon())
        assertEquals(Android254Icons.Error, ToastTone.Error.icon())
        assertEquals(Android254Icons.StarFilled, ToastTone.Celebrate.icon())
    }

    @Test
    fun `catalog lists every icon once`() {
        assertEquals(77, Android254IconCatalog.size)
        assertEquals(Android254IconCatalog.size, Android254IconCatalog.map { it.name }.toSet().size)
    }
}
