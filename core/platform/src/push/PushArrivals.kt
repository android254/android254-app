package ke.kotlinke.android254.core.platform.push

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

class PushArrivals {
    private val mutableArrivals = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val arrivals: Flow<Unit> = mutableArrivals

    fun publish() {
        mutableArrivals.tryEmit(Unit)
    }
}
