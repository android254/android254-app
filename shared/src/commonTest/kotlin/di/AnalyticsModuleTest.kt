package ke.kotlinke.android254.di

import ke.kotlinke.android254.analytics.NoOpAnalytics
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertSame

class AnalyticsModuleTest {
    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `analytics resolves to the no-op default with app module alone`() {
        initKoin()
        assertSame(NoOpAnalytics, KoinPlatformTools.defaultContext().get().get<Analytics>())
    }

    @Test
    fun `platform module overrides analytics with its own implementation`() {
        val fake = RecordingAnalytics()
        initKoin(listOf(module { single<Analytics> { fake } }))
        assertSame(fake, KoinPlatformTools.defaultContext().get().get<Analytics>())
    }
}
