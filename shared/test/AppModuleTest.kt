package ke.kotlinke.android254.di

import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import org.koin.mp.KoinPlatformTools
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AppModuleTest {
    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `app name binding resolves after initKoin`() {
        initKoin()
        assertEquals("Android254", KoinPlatformTools.defaultContext().get().get<String>(named("appName")))
    }
}
