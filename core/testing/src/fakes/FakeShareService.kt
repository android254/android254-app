package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.platform.share.ShareService

/** An in-memory [ShareService]. [shared] lists the texts it was asked to share, in order. */
class FakeShareService : ShareService {
    private val texts = mutableListOf<String>()

    /** The texts shared so far, in the order they were shared. */
    val shared: List<String>
        get() = texts.toList()

    override fun shareText(text: String) {
        texts += text
    }
}
