package ke.kotlinke.android254.di

import android.content.pm.ApplicationInfo
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatformTools
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidBuildFlagsTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    private fun setDebuggable(debuggable: Boolean) {
        val info = RuntimeEnvironment.getApplication().applicationInfo
        info.flags =
            if (debuggable) {
                info.flags or ApplicationInfo.FLAG_DEBUGGABLE
            } else {
                info.flags and ApplicationInfo.FLAG_DEBUGGABLE.inv()
            }
    }

    @Test
    fun `debuggable app binds debug build flags`() {
        setDebuggable(debuggable = true)
        initKoin(listOf(androidContextModule(RuntimeEnvironment.getApplication())))
        assertEquals(BuildFlags(isDebug = true), KoinPlatformTools.defaultContext().get().get<BuildFlags>())
    }

    @Test
    fun `non-debuggable app binds build flags with debug off`() {
        setDebuggable(debuggable = false)
        initKoin(listOf(androidContextModule(RuntimeEnvironment.getApplication())))
        assertEquals(BuildFlags(isDebug = false), KoinPlatformTools.defaultContext().get().get<BuildFlags>())
    }
}
