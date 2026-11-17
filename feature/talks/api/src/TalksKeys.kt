package ke.kotlinke.android254.feature.talks.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

/** Opens the Submit a talk flow, the Call for Speakers entry point. */
@Serializable data object SubmitTalkKey : NavKey

/** Opens the panel invitation for [submissionId], a talk submission that invited the viewer to its panel. */
@Serializable data class PanelInviteKey(
    val submissionId: String,
) : NavKey

/** Registers the talks keys for saved state. `talksModule` contributes it to Koin under the name "talks". */
val talksKeyRegistration =
    NavKeyRegistration {
        subclass(SubmitTalkKey::class, SubmitTalkKey.serializer())
        subclass(PanelInviteKey::class, PanelInviteKey.serializer())
    }
