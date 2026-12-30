package ke.kotlinke.android254.di

import ke.kotlinke.android254.analytics.NoOpAnalytics
import ke.kotlinke.android254.config.LegalLinksReaderImpl
import ke.kotlinke.android254.config.SupabaseConfigSource
import ke.kotlinke.android254.core.data.di.dataModule
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.legal.LegalLinksReader
import ke.kotlinke.android254.core.domain.sync.SyncManager
import ke.kotlinke.android254.core.local.di.localModule
import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.network.di.networkModule
import ke.kotlinke.android254.core.platform.di.platformModule
import ke.kotlinke.android254.core.platform.push.NoPushTokenSource
import ke.kotlinke.android254.core.platform.push.PushTokenRegistration
import ke.kotlinke.android254.core.platform.push.PushTokenSource
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.feature.checkin.impl.checkInModule
import ke.kotlinke.android254.feature.community.impl.communityModule
import ke.kotlinke.android254.feature.events.impl.eventsModule
import ke.kotlinke.android254.feature.home.impl.homeModule
import ke.kotlinke.android254.feature.jobs.impl.jobsModule
import ke.kotlinke.android254.feature.notifications.api.NotificationDestinations
import ke.kotlinke.android254.feature.notifications.impl.notificationsModule
import ke.kotlinke.android254.feature.onboarding.impl.onboardingModule
import ke.kotlinke.android254.feature.organise.impl.organiseModule
import ke.kotlinke.android254.feature.people.impl.peopleModule
import ke.kotlinke.android254.feature.profile.api.ProfileDebugLinks
import ke.kotlinke.android254.feature.profile.impl.profileModule
import ke.kotlinke.android254.feature.ratings.impl.ratingsModule
import ke.kotlinke.android254.feature.talks.api.PanelInviteKey
import ke.kotlinke.android254.feature.talks.impl.talksModule
import ke.kotlinke.android254.navigation.DebugMenuKey
import ke.kotlinke.android254.navigation.DeepLinkInbox
import ke.kotlinke.android254.navigation.appKeyRegistration
import ke.kotlinke.android254.navigation.notifications.NotificationDestinationsImpl
import ke.kotlinke.android254.navigation.notifications.viewmodel.UnreadNotificationsViewModel
import ke.kotlinke.android254.navigation.placeholderNavigationModule
import ke.kotlinke.android254.navigation.push.PushInbox
import ke.kotlinke.android254.navigation.push.viewmodel.TappedPushViewModel
import ke.kotlinke.android254.navigation.root.viewmodel.RootGateViewModel
import ke.kotlinke.android254.sync.NoOpSyncManager
import ke.kotlinke.android254.theme.viewmodel.AppThemeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val appModule =
    module {
        includes(placeholderNavigationModule)
        includes(homeModule)
        includes(communityModule)
        includes(checkInModule)
        includes(eventsModule)
        includes(jobsModule)
        includes(notificationsModule)
        includes(organiseModule)
        includes(peopleModule)
        includes(profileModule)
        includes(ratingsModule)
        includes(talksModule)
        includes(onboardingModule)
        includes(networkModule, localModule, dataModule, platformModule())
        includes(repositoryModule)
        // Lambda: the base URL is derived from the Supabase URL, which no constructor reference can do.
        single { NetworkConfig(baseUrl = BackendConfig.functionsUrl(get<SupabaseConfig>().url)) }
        // Lambda: platform modules bind the source; with none, or no file, it falls back to the placeholder.
        single { getOrNull<SupabaseConfigSource>()?.load() ?: BackendConfig.placeholderSupabaseConfig }
        // Lambda: only platform modules bind the source, so it can be missing, which a constructor reference can't express.
        single<LegalLinksReader> { LegalLinksReaderImpl(getOrNull()) }
        single(named("appName")) { "Android254" }
        single { DeepLinkInbox() }
        singleOf(::PushInbox)
        viewModelOf(::TappedPushViewModel)
        viewModelOf(::RootGateViewModel)
        viewModelOf(::AppThemeViewModel)
        viewModelOf(::UnreadNotificationsViewModel)
        singleOf(::NotificationDestinationsImpl) { bind<NotificationDestinations>() }
        // Android's module overrides this. iOS can't: a second BuildFlags declaration in this module breaks the native build.
        singleOf(::defaultBuildFlags)
        singleOf(::profileDebugLinks)
        // No-op until a platform module overrides it with the real implementation.
        single<Analytics> { NoOpAnalytics }
        // No-op until a platform module overrides it with the background sync.
        singleOf(::NoOpSyncManager) { bind<SyncManager>() }
        navKeys("app", appKeyRegistration)
    }

internal fun profileDebugLinks(buildFlags: BuildFlags): ProfileDebugLinks =
    if (buildFlags.isDebug) {
        ProfileDebugLinks(
            debugMenu = DebugMenuKey,
            panelInvite = PanelInviteKey(Fixtures.panelInvitationForMe.submissionId.value),
        )
    } else {
        ProfileDebugLinks()
    }

/** Process-wide, so push registration outlives the caller of [initKoin]. */
private val pushRegistrationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/**
 * Starts Koin with [appModule], then [platformModules]. A platform module can override a binding
 * from [appModule], such as `Analytics`, because it is loaded later. Safe to call again: it only
 * starts Koin when it isn't running yet. On that first start it also launches push token
 * registration once, on a process-wide scope, when the build has push set up.
 */
fun initKoin(platformModules: List<Module> = emptyList()) {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        val koin = startKoin { modules(listOf(appModule) + platformModules) }.koin
        if (koin.get<PushTokenSource>() != NoPushTokenSource) {
            val registration = koin.get<PushTokenRegistration>()
            pushRegistrationScope.launch { registration.run() }
        }
    }
}
