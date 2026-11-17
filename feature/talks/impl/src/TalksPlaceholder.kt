package ke.kotlinke.android254.feature.talks.impl

import ke.kotlinke.android254.core.ui.resources.Android254Strings
import org.jetbrains.compose.resources.StringResource

/** The talks screens that still show placeholder text. Each names its own message. */
internal enum class TalksPlaceholder(
    val message: StringResource,
) {
    SubmitTalk(Android254Strings.TalksSubmitPlaceholder),
    PanelInvite(Android254Strings.TalksPanelInvitePlaceholder),
}
