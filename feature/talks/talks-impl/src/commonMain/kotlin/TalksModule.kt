package ke.kotlinke.android254.feature.talks.impl

import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.talks.api.MyTalksKey
import ke.kotlinke.android254.feature.talks.api.PanelInviteKey
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
import ke.kotlinke.android254.feature.talks.api.TalkDetailsKey
import ke.kotlinke.android254.feature.talks.api.talksKeyRegistration
import ke.kotlinke.android254.feature.talks.impl.details.TalkDetailsRoute
import ke.kotlinke.android254.feature.talks.impl.details.viewmodel.TalkDetailsViewModel
import ke.kotlinke.android254.feature.talks.impl.invite.InviteSpeakerViewModel
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalksRoute
import ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel.MyTalksViewModel
import ke.kotlinke.android254.feature.talks.impl.panelinvite.PanelInviteRoute
import ke.kotlinke.android254.feature.talks.impl.panelinvite.PanelInviteViewModel
import ke.kotlinke.android254.feature.talks.impl.submit.SubmitTalkRoute
import ke.kotlinke.android254.feature.talks.impl.submit.SubmitTalkViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The talks feature's entries and saved-state keys. Its screens are placeholders until their tasks land. */
val talksModule =
    module {
        navigation<SubmitTalkKey> { key -> SubmitTalkRoute(submissionId = key.submissionId?.let(::TalkSubmissionId)) }
        navigation<MyTalksKey> { MyTalksRoute() }
        navigation<PanelInviteKey> { key -> PanelInviteRoute(submissionId = TalkSubmissionId(key.submissionId)) }
        navigation<TalkDetailsKey> { key -> TalkDetailsRoute(submissionId = TalkSubmissionId(key.submissionId)) }
        // A lambda, because the Koin compiler plugin can't resolve submissionId from a constructor reference: it arrives with parametersOf (the submission to open, absent for a new draft).
        viewModel { params -> SubmitTalkViewModel(params.getOrNull(), get(), get(), get(), get()) }
        viewModel { params -> InviteSpeakerViewModel(params.get(), get(), get(), get()) }
        viewModel { params -> PanelInviteViewModel(params.get(), get(), get()) }
        viewModel { params -> TalkDetailsViewModel(params.get(), get(), get(), get(), get(), get()) }
        viewModelOf(::MyTalksViewModel)
        navKeys("talks", talksKeyRegistration)
    }
