package ke.kotlinke.android254.work

import ke.kotlinke.android254.di.androidContextModule
import ke.kotlinke.android254.di.appModule
import ke.kotlinke.android254.di.workModule
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.Module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertIs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppWorkerFactoryWiringTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    private fun startWith(vararg overrides: Module): Koin =
        startKoin {
            modules(listOf(appModule, androidContextModule(RuntimeEnvironment.getApplication())) + overrides)
        }.koin

    @Test
    fun `app graph builds each worker by name`() {
        val koin = startWith(workModule)
        val factory = koin.get<AppWorkerFactory>()

        assertIs<SyncWorker>(factory.createWorker(SYNC_WORKER))
        assertIs<ResendWorker>(factory.createWorker(RESEND_WORKER))
    }
}
