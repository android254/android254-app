package ke.kotlinke.android254.core.platform.share

/** Opens the system share sheet. Each platform supplies its own implementation through `platformModule`. */
interface ShareService {
    /** Shares [text] as plain text through the platform's share sheet. Returns without waiting for the user's choice. */
    fun shareText(text: String)
}
