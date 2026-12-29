package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.ids.MemberId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeSentRequests {
    val ids = MutableStateFlow<Set<MemberId>>(emptySet())

    fun add(memberId: MemberId) = ids.update { it + memberId }

    fun remove(memberId: MemberId) = ids.update { it - memberId }
}
