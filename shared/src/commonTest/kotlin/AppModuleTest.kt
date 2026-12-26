package ke.kotlinke.android254.di

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.config.SupabaseConfigSource
import ke.kotlinke.android254.config.WebsiteConfigSource
import ke.kotlinke.android254.core.domain.legal.LegalLinksReader
import ke.kotlinke.android254.core.domain.legal.models.LegalLinksDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.sync.SyncManager
import ke.kotlinke.android254.core.navigation.EntryInstaller
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.navigation.navigationEntryProvider
import ke.kotlinke.android254.core.navigation.navigationSavedStateConfiguration
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.platform.push.NoPushTokenSource
import ke.kotlinke.android254.core.platform.push.PushTokenSource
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
    fun `a build without a config file uses the placeholder`() {
        assertEquals(SupabaseConfig("https://example.supabase.co", ""), supabaseConfig(file = null))
    }

    @Test
    fun `a build with a config file uses it`() {
        val file = SupabaseConfig("https://abc.supabase.co", "key")
        assertEquals(file, supabaseConfig(file = file))
    }

    private fun supabaseConfig(file: SupabaseConfig?): SupabaseConfig {
        val source =
            object : SupabaseConfigSource {
                override fun load(): SupabaseConfig? = file
            }
        val platformModule =
            module {
                single<SupabaseConfigSource> { source }
            }
        initKoin(listOf(platformModule))
        return KoinPlatformTools.defaultContext().get().get()
    }

    @Test
    fun `a build without a website address has no legal links`() {
        initKoin()
        val reader = KoinPlatformTools.defaultContext().get().get<LegalLinksReader>()
        assertEquals(DomainResult.Failure(DomainError.NotFound), reader.readLegalLinks())
    }

    @Test
    fun `a build with a website address links to its legal pages`() {
        val source =
            object : WebsiteConfigSource {
                override fun loadUrl(): String = "https://site.example"
            }
        val platformModule =
            module {
                single<WebsiteConfigSource> { source }
            }
        initKoin(listOf(platformModule))
        val reader = KoinPlatformTools.defaultContext().get().get<LegalLinksReader>()
        assertEquals(
            DomainResult.Success(
                LegalLinksDomain(
                    termsUrl = "https://site.example/terms",
                    codeOfConductUrl = "https://site.example/code-of-conduct",
                    privacyPolicyUrl = "https://site.example/privacy",
                ),
            ),
            reader.readLegalLinks(),
        )
    }

    @Test
    fun `app modules give one entry installer per root and placeholder key`() {
        initKoin()
        val koin = KoinPlatformTools.defaultContext().get()
        assertEquals(23, koin.getAll<EntryInstaller>().size)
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
