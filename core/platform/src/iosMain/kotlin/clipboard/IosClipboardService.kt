package ke.kotlinke.android254.core.platform.clipboard

import ke.kotlinke.android254.core.domain.result.DomainResult
import platform.UIKit.UIPasteboard

class IosClipboardService : ClipboardService {
    override fun copyText(
        label: String,
        text: String,
        sensitive: Boolean,
    ): DomainResult<Boolean> {
        UIPasteboard.generalPasteboard.string = text
        return DomainResult.Success(true)
    }
}
