package ke.kotlinke.android254.di

import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatformTools
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BuildFlagsTest {
    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `app module alone resolves build flags with debug off`() {
        initKoin()
        assertEquals(BuildFlags(isDebug = false), KoinPlatformTools.defaultContext().get().get<BuildFlags>())
    }
}
