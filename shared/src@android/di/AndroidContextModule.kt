package ke.kotlinke.android254.di

import android.content.Context
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Binds the Android [Context] that `core/data` and `core/local` resolve their platform pieces from. Pass the application
 * context and add the result to [initKoin] as a platform module.
 */
fun androidContextModule(context: Context): Module =
    module {
        // Lambda: the instance comes from the caller, so no reference can build it from the graph.
        single<Context> { context }
    }

/** Starts Koin with the Android [Context] bound. androidApp passes only the context, since it doesn't see Koin. */
fun initKoinWithContext(context: Context) {
    initKoin(listOf(androidContextModule(context), workModule))
}
