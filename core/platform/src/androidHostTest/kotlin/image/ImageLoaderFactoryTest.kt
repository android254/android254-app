package ke.kotlinke.android254.core.platform.image

import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImageLoaderFactoryTest {
    private val loader = newImageLoader(ApplicationProvider.getApplicationContext())

    @Test
    fun theLoaderHasAMemoryCache() {
        assertNotNull(loader.memoryCache)
    }

    @Test
    fun theLoaderHasA50MegabyteDiskCache() {
        assertEquals(50L * 1024 * 1024, loader.diskCache?.maxSize)
    }
}
