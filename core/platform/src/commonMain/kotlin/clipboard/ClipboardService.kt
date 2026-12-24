package ke.kotlinke.android254.core.platform.clipboard

import ke.kotlinke.android254.core.domain.result.DomainResult

interface ClipboardService {
    fun copyText(
        label: String,
        text: String,
        sensitive: Boolean = false,
    ): DomainResult<Boolean>
}
