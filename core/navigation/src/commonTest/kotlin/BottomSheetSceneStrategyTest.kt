package ke.kotlinke.android254.core.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.SceneStrategyScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

private data object SheetTestBaseKey : NavKey

private data object SheetTestSheetKey : SheetKey

private data object SheetTestPlainKey : NavKey

class BottomSheetSceneStrategyTest {
    private val strategy =
        BottomSheetSceneStrategy<NavKey>(
            onBack = {},
            container = { _, content -> content() },
        )

    private val base = NavEntry<NavKey>(SheetTestBaseKey) {}
    private val sheet =
        NavEntry<NavKey>(
            key = SheetTestSheetKey,
            metadata = sceneMetadataOf(SheetTestSheetKey),
        ) {}
    private val plain = NavEntry<NavKey>(SheetTestPlainKey) {}

    private fun calculate(entries: List<NavEntry<NavKey>>) =
        with(strategy) {
            SceneStrategyScope<NavKey>().calculateScene(entries)
        }

    @Test
    fun `a sheet over an entry shows the sheet and overlays the entry beneath`() {
        val scene = calculate(listOf(base, sheet))

        assertIs<OverlayScene<NavKey>>(scene)
        assertEquals(listOf(sheet), scene.entries)
        assertEquals(listOf(base), scene.overlaidEntries)
    }

    @Test
    fun `two calls over the same entries give equal scenes`() {
        val first = calculate(listOf(base, sheet))
        val second = calculate(listOf(base, sheet))

        assertEquals(first, second)
    }

    @Test
    fun `a top entry without sheet metadata gives no scene`() {
        assertNull(calculate(listOf(base, plain)))
    }

    @Test
    fun `a sheet with nothing beneath it gives no scene`() {
        assertNull(calculate(listOf(sheet)))
    }

    @Test
    fun `an empty list gives no scene`() {
        assertNull(calculate(emptyList()))
    }
}
