package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.data.di.dataModule
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.sync.Syncable
import ke.kotlinke.android254.core.local.di.localModule
import ke.kotlinke.android254.work.AppWorkerFactory
import ke.kotlinke.android254.work.RESEND_WORKER
import ke.kotlinke.android254.work.ResendWorker
import ke.kotlinke.android254.work.SYNC_WORKER
import ke.kotlinke.android254.work.SyncLock
import ke.kotlinke.android254.work.SyncWorker
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * Koin bindings for background work on Android: the [SyncLock], and the [AppWorkerFactory] that WorkManager builds workers with.
 *
 * The syncables are an explicit list, not `getAll()`, because repositories go real one at a time. A repository joins sync
 * by being added to this list. `EventRepository` stays the fake until the switch flips.
 */
val workModule =
    module {
        // The Koin compiler plugin checks each module on its own, so the modules the workers depend on are included here.
        includes(localModule, dataModule, repositoryModule)
        singleOf(::SyncLock)
        single {
            // Lambdas: a worker's dependencies resolve when that worker is built, not when the graph starts.
            // The syncables are listed one by one here, not gathered with getAll(), so each repository goes real on its own.
            AppWorkerFactory(
                mapOf(
                    SYNC_WORKER to { SyncWorker(listOf<Syncable>(get<EventRepository>()), get(), get(), get()) },
                    RESEND_WORKER to { ResendWorker(get()) },
                ),
            )
        }
    }
