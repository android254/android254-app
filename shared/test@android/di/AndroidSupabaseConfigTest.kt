package ke.kotlinke.android254.di

import ke.kotlinke.android254.config.AssetSupabaseConfigSource
import ke.kotlinke.android254.config.SupabaseConfigSource
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatformTools
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertIs

@RunWith(RobolectricTestRunner::class)
class AndroidSupabaseConfigTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `android reads the asset and falls back to the placeholder without one`() {
        initKoin(listOf(androidContextModule(RuntimeEnvironment.getApplication())))
        val koin = KoinPlatformTools.defaultContext().get()

        assertIs<AssetSupabaseConfigSource>(koin.get<SupabaseConfigSource>())
        assertEquals(
            SupabaseConfig(BackendConfig.SUPABASE_URL, BackendConfig.SUPABASE_PUBLISHABLE_KEY),
            koin.get<SupabaseConfig>(),
        )
    }
}
