package ke.kotlinke.android254.spike

import org.koin.dsl.module

val spikeModule =
    module {
        single { "hello" }
    }
