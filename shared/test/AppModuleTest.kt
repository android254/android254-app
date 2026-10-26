package ke.kotlinke.android254.di

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.EntryInstaller
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.navigation.navigationSavedStateConfiguration
import ke.kotlinke.android254.navigation.DeepLinkInbox
import ke.kotlinke.android254.navigation.PlaceholderDetail
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import org.koin.mp.KoinPlatformTools
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame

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

    @Test
    fun `app modules give one entry installer per root and placeholder detail`() {
        initKoin()
        val installers = KoinPlatformTools.defaultContext().get().getAll<EntryInstaller>()
        assertEquals(5, installers.size)
    }

    @Test
    fun `deep link inbox resolves after initKoin`() {
        initKoin()
        assertNotNull(KoinPlatformTools.defaultContext().get().get<DeepLinkInbox>())
    }

    @Test
    fun `deep link inbox resolves to the same instance twice`() {
        initKoin()
        val koin = KoinPlatformTools.defaultContext().get()
        assertSame(koin.get<DeepLinkInbox>(), koin.get<DeepLinkInbox>())
    }

    @Test
    fun `koin built configuration round trips a placeholder detail key`() {
        initKoin()
        val configuration = KoinPlatformTools.defaultContext().get().navigationSavedStateConfiguration()
        val json = Json { serializersModule = configuration.serializersModule }
        val serializer = PolymorphicSerializer(NavKey::class)
        val key: NavKey = PlaceholderDetail(TopLevelDestination.Events, 2)
        assertEquals(key, json.decodeFromString(serializer, json.encodeToString(serializer, key)))
    }
}
