package ke.kotlinke.android254.feature.talks.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

/** Opens the Submit a talk flow, the Call for Speakers entry point. A [submissionId] opens that draft; none starts a new one. */
@Serializable data class SubmitTalkKey(
    val submissionId: String? = null,
) : NavKey

/** Opens My talks, the viewer's own submissions. */
@Serializable data object MyTalksKey : NavKey

/** Opens the panel invitation for [submissionId], a talk submission that invited the viewer to its panel. */
@Serializable data class PanelInviteKey(
    val submissionId: String,
) : NavKey

/** Opens the read-only Talk details for the viewer's own submission [submissionId]. */
@Serializable data class TalkDetailsKey(
    val submissionId: String,
) : NavKey

/** Registers the talks keys for saved state. `talksModule` contributes it to Koin under the name "talks". */
val talksKeyRegistration =
    NavKeyRegistration {
        subclass(SubmitTalkKey::class, SubmitTalkKey.serializer())
        subclass(MyTalksKey::class, MyTalksKey.serializer())
        subclass(PanelInviteKey::class, PanelInviteKey.serializer())
        subclass(TalkDetailsKey::class, TalkDetailsKey.serializer())
    }
