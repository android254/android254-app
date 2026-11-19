package ke.kotlinke.android254.feature.jobs.impl.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.jobs.api.JobDetailKey
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The Job board screen: builds its ViewModel, hands it the resolved card strings, shows its toasts, navigates to a
 * job, to the Profile tab and out to links, and renders [JobBoardContent].
 */
@Composable
internal fun JobBoardRoute() {
    val viewModel: JobBoardViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val jobs = viewModel.jobs.collectAsLazyPagingItems()
    val labels = rememberJobLabels()
    LaunchedEffect(labels) {
        viewModel.onEvent(JobBoardEvent.LabelsResolved(labels))
    }
    // The search field drops focus that Compose gives it on its own (clearTouchAutoFocus). A clear-all also drops
    // focus, but only in touch mode, so keyboard users keep their focus and Tab order.
    val focusManager = LocalFocusManager.current
    val inputModeManager = LocalInputModeManager.current
    val clearTouchFocus = {
        if (inputModeManager.inputMode == InputMode.Touch) {
            focusManager.clearFocus()
        }
    }
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val toasts = rememberToastController()
    val signInMessage = stringResource(Android254Strings.JobsSignInToSave)
    val saveFailedMessage = stringResource(Android254Strings.JobsSaveFailed)
    val openLinkFailedMessage = stringResource(Android254Strings.JobsOpenLinkFailed)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is JobBoardEffect.NavigateToJob -> {
                navigator.push(JobDetailKey(effect.jobId.value))
            }

            JobBoardEffect.SelectProfileTab -> {
                navigator.selectTab(TopLevelDestination.Profile)
            }

            is JobBoardEffect.OpenUrl -> {
                @Suppress("TooGenericExceptionCaught")
                try {
                    uriHandler.openUri(effect.url)
                } catch (_: Exception) {
                    toasts.show(ToastMessage(openLinkFailedMessage, ToastTone.Error))
                }
            }

            JobBoardEffect.SignInToSave -> {
                toasts.show(ToastMessage(signInMessage, ToastTone.Info))
            }

            JobBoardEffect.SaveFailed -> {
                toasts.show(ToastMessage(saveFailedMessage, ToastTone.Error))
            }
        }
    }
    val message = boardMessage(jobs.loadState.refresh, jobs.itemCount, state.query, state.filters, state.offline)
    JobBoardContent(
        state = state,
        jobs = jobs,
        message = message,
        onEvent = { event ->
            if (event == JobBoardEvent.ClearSearchAndFilters) {
                clearTouchFocus()
            }
            viewModel.onEvent(event)
        },
    )
}

/** The card strings, resolved from resources. The age templates carry [JobLabels.COUNT_TOKEN] for the number. */
@Composable
internal fun rememberJobLabels(): JobLabels {
    val count = JobLabels.COUNT_TOKEN
    return JobLabels(
        onsite = stringResource(Android254Strings.JobsWorkModeOnsite),
        remote = stringResource(Android254Strings.JobsWorkModeRemote),
        hybrid = stringResource(Android254Strings.JobsWorkModeHybrid),
        remoteOk = stringResource(Android254Strings.JobsRemoteOk),
        onsiteInLine = stringResource(Android254Strings.JobsCompanyLineOnsite),
        remoteInLine = stringResource(Android254Strings.JobsCompanyLineRemote),
        hybridInLine = stringResource(Android254Strings.JobsCompanyLineHybrid),
        fullTime = stringResource(Android254Strings.JobsEmploymentFullTime),
        partTime = stringResource(Android254Strings.JobsEmploymentPartTime),
        contract = stringResource(Android254Strings.JobsEmploymentContract),
        internship = stringResource(Android254Strings.JobsEmploymentInternship),
        competitive = stringResource(Android254Strings.JobsSalaryCompetitive),
        today = stringResource(Android254Strings.JobsPostedToday),
        hoursAgo = stringResource(Android254Strings.JobsPostedHoursAgo, count),
        daysAgo = stringResource(Android254Strings.JobsPostedDaysAgo, count),
        weeksAgo = stringResource(Android254Strings.JobsPostedWeeksAgo, count),
    )
}
