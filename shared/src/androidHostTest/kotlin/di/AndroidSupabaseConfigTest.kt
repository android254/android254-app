package ke.kotlinke.android254.di

import ke.kotlinke.android254.config.AssetFirebaseConfigSource
import ke.kotlinke.android254.config.AssetSupabaseConfigSource
import ke.kotlinke.android254.config.SupabaseConfigSource
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.platform.push.FirebaseConfigSource
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatformTools
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidSupabaseConfigTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `android reads the assets and has no backend or push without them`() {
        initKoin(listOf(androidContextModule(RuntimeEnvironment.getApplication())))
        val koin = KoinPlatformTools.defaultContext().get()

        assertIs<AssetSupabaseConfigSource>(koin.get<SupabaseConfigSource>())
        assertEquals(BackendConfig.placeholderSupabaseConfig, koin.get<SupabaseConfig>())
        assertIs<AssetFirebaseConfigSource>(koin.get<FirebaseConfigSource>())
        assertNull(koin.get<FirebaseConfigSource>().load())
    }
}
