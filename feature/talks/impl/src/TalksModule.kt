package ke.kotlinke.android254.feature.talks.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.talks.api.PanelInviteKey
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
import ke.kotlinke.android254.feature.talks.api.talksKeyRegistration
import ke.kotlinke.android254.feature.talks.impl.invite.InviteSpeakerViewModel
import ke.kotlinke.android254.feature.talks.impl.submit.SubmitTalkRoute
import ke.kotlinke.android254.feature.talks.impl.submit.SubmitTalkViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The talks feature's entries and saved-state keys. Its screens are placeholders until their tasks land. */
val talksModule =
    module {
        navigation<SubmitTalkKey> { SubmitTalkRoute() }
        navigation<PanelInviteKey> { TalksPlaceholderRoute(placeholder = TalksPlaceholder.PanelInvite) }
        viewModelOf(::SubmitTalkViewModel)
        // The sheet passes its submissionId with parametersOf, which the constructor reference picks up.
        viewModelOf(::InviteSpeakerViewModel)
        navKeys("talks", talksKeyRegistration)
    }
