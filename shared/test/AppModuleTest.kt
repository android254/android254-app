package ke.kotlinke.android254.di

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.config.SupabaseConfigSource
import ke.kotlinke.android254.core.domain.notifications.PushTokenRegistrar
import ke.kotlinke.android254.core.domain.sync.SyncManager
import ke.kotlinke.android254.core.navigation.EntryInstaller
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.navigation.navigationEntryProvider
import ke.kotlinke.android254.core.navigation.navigationSavedStateConfiguration
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.platform.push.NoPushTokenSource
import ke.kotlinke.android254.core.platform.push.PushTokenRegistration
import ke.kotlinke.android254.core.platform.push.PushTokenSource
import ke.kotlinke.android254.core.testing.fakes.FakePushTokenRegistrar
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.SessionDetailKey
import ke.kotlinke.android254.feature.jobs.api.JobDetailKey
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import ke.kotlinke.android254.navigation.DeepLinkInbox
import ke.kotlinke.android254.navigation.PlaceholderDetail
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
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
    fun `a release build without a config file uses the placeholder`() {
        assertEquals(
            SupabaseConfig("https://example.supabase.co", ""),
            supabaseConfig(isDebug = false, file = null),
        )
    }

    @Test
    fun `a debug build without a config file uses staging`() {
        assertEquals(
            SupabaseConfig(BackendConfig.STAGING_SUPABASE_URL, BackendConfig.STAGING_SUPABASE_PUBLISHABLE_KEY),
            supabaseConfig(isDebug = true, file = null),
        )
    }

    @Test
    fun `a config file wins in a debug build`() {
        val file = SupabaseConfig("https://abc.supabase.co", "key")
        assertEquals(file, supabaseConfig(isDebug = true, file = file))
    }

    @Test
    fun `a config file wins in a release build`() {
        val file = SupabaseConfig("https://abc.supabase.co", "key")
        assertEquals(file, supabaseConfig(isDebug = false, file = file))
    }

    private fun supabaseConfig(
        isDebug: Boolean,
        file: SupabaseConfig?,
    ): SupabaseConfig {
        val source =
            object : SupabaseConfigSource {
                override fun load(): SupabaseConfig? = file
            }
        val platformModule =
            module {
                single { BuildFlags(isDebug = isDebug) }
                single<SupabaseConfigSource> { source }
            }
        initKoin(listOf(platformModule))
        return KoinPlatformTools.defaultContext().get().get()
    }

    @Test
    fun `app modules give one entry installer per root and placeholder key`() {
        initKoin()
        val koin = KoinPlatformTools.defaultContext().get()
        assertEquals(20, koin.getAll<EntryInstaller>().size)
        val provider = koin.navigationEntryProvider()
        assertNotEquals(provider(MemberProfileKey("member-1")).contentKey, provider(JobDetailKey("job-1")).contentKey)
        assertNotEquals(provider(SessionDetailKey("session-1")).contentKey, provider(EventDetailKey("session-1")).contentKey)
    }

    @Test
    fun `sync manager resolves from app module and emits not syncing`() =
        runTest {
            initKoin()
            val manager = KoinPlatformTools.defaultContext().get().get<SyncManager>()
            assertEquals(false, manager.isSyncing.first())
        }

    @Test
    fun `push token source is the no-op source when no firebase config is set`() {
        initKoin()
        assertSame(NoPushTokenSource, KoinPlatformTools.defaultContext().get().get<PushTokenSource>())
    }

    @Test
    fun `push token registrar resolves to the fake registrar`() {
        initKoin()
        assertIs<FakePushTokenRegistrar>(KoinPlatformTools.defaultContext().get().get<PushTokenRegistrar>())
    }

    @Test
    fun `push token registration resolves after initKoin`() {
        initKoin()
        assertNotNull(KoinPlatformTools.defaultContext().get().get<PushTokenRegistration>())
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
