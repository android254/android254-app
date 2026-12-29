package ke.kotlinke.android254.di

import android.content.Context
import android.content.pm.ApplicationInfo
import ke.kotlinke.android254.config.AssetFirebaseConfigSource
import ke.kotlinke.android254.config.AssetSupabaseConfigSource
import ke.kotlinke.android254.config.AssetWebsiteConfigSource
import ke.kotlinke.android254.config.SupabaseConfigSource
import ke.kotlinke.android254.config.WebsiteConfigSource
import ke.kotlinke.android254.core.platform.push.FirebaseConfigSource
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * Binds the Android [Context] that `core/data` and `core/local` resolve their platform pieces from, and the
 * [BuildFlags] read from the app's debuggable flag. Pass the application context and add the result to [initKoin] as a
 * platform module.
 */
fun androidContextModule(context: Context): Module =
    module {
        // Lambda: the instance comes from the caller, so no reference can build it from the graph.
        single<Context> { context }
        // Lambda: the flag is read from the caller's context, so no reference can build it from the graph.
        single { BuildFlags(isDebug = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) }
        singleOf(::AssetSupabaseConfigSource) { bind<SupabaseConfigSource>() }
        singleOf(::AssetFirebaseConfigSource) { bind<FirebaseConfigSource>() }
        singleOf(::AssetWebsiteConfigSource) { bind<WebsiteConfigSource>() }
    }

/** Starts Koin with the Android [Context] bound. androidApp passes only the context, since it doesn't see Koin. */
fun initKoinWithContext(context: Context) {
    initKoin(listOf(androidContextModule(context), workModule))
}
