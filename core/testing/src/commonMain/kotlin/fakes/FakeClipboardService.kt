package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.platform.clipboard.ClipboardService

class FakeClipboardService : ClipboardService {
    private val texts = mutableListOf<String>()

    val copied: List<String>
        get() = texts.toList()

    var failWith: DomainError? = null

    override fun copyText(
        label: String,
        text: String,
        sensitive: Boolean,
    ): DomainResult<Boolean> {
        failWith?.let { return DomainResult.Failure(it) }
        texts += text
        return DomainResult.Success(true)
    }
}
