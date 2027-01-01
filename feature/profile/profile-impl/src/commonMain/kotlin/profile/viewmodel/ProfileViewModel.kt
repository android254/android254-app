package ke.kotlinke.android254.feature.profile.impl.profile.viewmodel

import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import androidx.paging.PagingData
import androidx.paging.cachedIn
import ke.kotlinke.android254.core.domain.activity.MemberActivityRepository
import ke.kotlinke.android254.core.domain.activity.models.BadgeDomain
import ke.kotlinke.android254.core.domain.activity.models.MemberActivityDomain
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.BadgeId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.onboarding.api.AuthCallback
import ke.kotlinke.android254.feature.onboarding.api.AuthCallbackInbox
import ke.kotlinke.android254.feature.organise.api.MyMeetupsKey
import ke.kotlinke.android254.feature.profile.api.EditProfileKey
import ke.kotlinke.android254.feature.profile.api.MentorshipsKey
import ke.kotlinke.android254.feature.profile.api.ProfileDebugLinks
import ke.kotlinke.android254.feature.profile.api.SettingsKey
import ke.kotlinke.android254.feature.talks.api.MyTalksKey
import ke.kotlinke.android254.feature.talks.api.TalkDetailsKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

private val UNLOCK_TIME = 3.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val callbackInbox: AuthCallbackInbox,
    private val memberRepository: MemberRepository,
    private val topicRepository: TopicRepository,
    private val activityRepository: MemberActivityRepository,
    private val clock: Clock,
    private val debugLinks: ProfileDebugLinks,
    talkSubmissionRepository: TalkSubmissionRepository,
) : Android254ViewModel<ProfileUiState, ProfileEvent, ProfileEffect>(initialState(debugLinks)) {
    val talks: Flow<PagingData<TalkSubmission>> = talkSubmissionRepository.observeMySubmissions().cachedIn(viewModelScope)

    private val onScreen = MutableStateFlow(false)
    private var loadJob: Job? = null
    private var shownFor: AuthDomain? = null
    private var member: Member? = null
    private var myTopics: List<Topic>? = null
    private var activity: MemberActivityDomain? = null
    private val readyToUnlock = mutableSetOf<BadgeId>()
    private val unlocking = mutableSetOf<BadgeId>()

    init {
        load()
        observeSignInCallbacks()
    }

    override fun onEvent(event: ProfileEvent) {
        when (event) {
            ProfileEvent.Shown -> onScreen.value = true
            ProfileEvent.Hidden -> onScreen.value = false
            ProfileEvent.RetryClicked -> load()
            ProfileEvent.EditProfileClicked -> navigate(EditProfileKey)
            ProfileEvent.EditTopicsClicked -> setState { copy(editingTopics = true) }
            ProfileEvent.TopicsSheetClosed -> setState { copy(editingTopics = false) }
            is ProfileEvent.LinkClicked -> sendEffect(ProfileEffect.OpenUrl(event.url))
            is ProfileEvent.BadgeShown -> unlock(event.id)
            is ProfileEvent.TalkClicked -> navigate(TalkDetailsKey(event.id.value))
            ProfileEvent.AllTalksClicked -> navigate(MyTalksKey)
            ProfileEvent.MeetupsClicked -> navigate(MyMeetupsKey)
            ProfileEvent.MentorshipsClicked -> navigate(MentorshipsKey)
            ProfileEvent.SettingsClicked -> navigate(SettingsKey)
            ProfileEvent.SignInClicked -> linkGithub()
            ProfileEvent.SignOutClicked -> signOut()
            ProfileEvent.DebugMenuClicked -> debugLinks.debugMenu?.let(::navigate)
            ProfileEvent.PanelInviteClicked -> debugLinks.panelInvite?.let(::navigate)
        }
    }

    private fun navigate(key: NavKey) {
        sendEffect(ProfileEffect.Navigate(key))
    }

    private fun load() {
        loadJob?.cancel()
        loadJob =
            viewModelScope.launch {
                authRepository.auth.distinctUntilChanged().collectLatest { auth ->
                    if (auth != shownFor) {
                        clear()
                        shownFor = auth
                    } else {
                        setState { copy(loading = member == null, failed = false, activityFailed = false) }
                    }
                    when (auth) {
                        is AuthDomain.SignedIn -> observeProfile(auth)
                        AuthDomain.Guest -> setState { copy(loading = false, guest = true) }
                        AuthDomain.SignedOut -> setState { copy(loading = false) }
                    }
                }
            }
    }

    private fun clear() {
        member = null
        myTopics = null
        activity = null
        readyToUnlock.clear()
        unlocking.clear()
        setState { initialState(debugLinks) }
    }

    private suspend fun observeProfile(auth: AuthDomain.SignedIn) =
        coroutineScope {
            launch {
                memberRepository.observeMe().collect { result ->
                    result
                        .onSuccess { me ->
                            member = me
                            setState { copy(account = auth.email?.ifBlank { null } ?: "@${me.githubHandle}") }
                            show()
                        }.onFailure { error ->
                            if (member == null) {
                                setState { copy(loading = false, failed = true, offline = error == DomainError.Network) }
                            }
                        }
                }
            }
            launch {
                topicRepository.observeMyTopics().collect { topics ->
                    myTopics = topics
                    show()
                }
            }
            launch {
                activityRepository.observeActivity().collect { result ->
                    result
                        .onSuccess(::onActivity)
                        .onFailure { error ->
                            if (activity == null) {
                                setState { copy(activityFailed = true, activityOffline = error == DomainError.Network) }
                            }
                        }
                }
            }
        }

    private fun onActivity(loaded: MemberActivityDomain) {
        activity = loaded
        val newBadges = loaded.badges.filter { it.isNew && it.id !in unlocking }.map { it.id }
        readyToUnlock += newBadges
        show()
        val recorded = loaded.badges.filter { it.earnedAt != null && !it.isNew }.mapTo(HashSet()) { it.id }
        viewModelScope.launch { activityRepository.markBadgesSeen(recorded) }
    }

    private fun show() {
        val current = activity
        setState {
            copy(
                loading = member == null && !failed,
                failed = failed && member == null,
                header = member?.toHeader(newMember = current?.meetupsAttended == 0),
                topics = myTopics?.ranked(current?.topicCounts.orEmpty()),
                journey = current?.toJourney(),
                badges = badgesOf(current),
                mentorships = current?.let { ProfileMentorships(it.mentorCount, it.mentorshipRequestCount) },
                activityFailed = activityFailed && current == null,
            )
        }
    }

    private fun badgesOf(activity: MemberActivityDomain?): List<ProfileBadge> {
        val today = clock.now().toEatDate()
        return activity?.badges.orEmpty().map { it.toProfileBadge(status = statusOf(it), today = today) }
    }

    private fun statusOf(badge: BadgeDomain): ProfileBadgeStatus =
        when {
            badge.earnedAt == null -> ProfileBadgeStatus.Locked
            badge.id in unlocking -> ProfileBadgeStatus.Unlocking
            badge.id in readyToUnlock -> ProfileBadgeStatus.ReadyToUnlock
            else -> ProfileBadgeStatus.Earned
        }

    private fun unlock(id: BadgeId) {
        if (!readyToUnlock.remove(id)) {
            return
        }
        unlocking += id
        show()
        viewModelScope.launch {
            activityRepository.markBadgesSeen(setOf(id))
            delay(UNLOCK_TIME)
            unlocking -= id
            show()
        }
    }

    private fun observeSignInCallbacks() {
        viewModelScope.launch {
            combine(authRepository.auth, onScreen) { auth, visible -> visible && auth == AuthDomain.Guest }
                .distinctUntilChanged()
                .flatMapLatest { listening ->
                    when (listening) {
                        true -> callbackInbox.callbacks
                        false -> emptyFlow()
                    }
                }.collect(::onSignInCallback)
        }
    }

    private suspend fun onSignInCallback(callback: AuthCallback) {
        when (callback) {
            is AuthCallback.Code -> signingIn { authRepository.completeGithubSignIn(callback.code) }
            AuthCallback.AccountExists -> signingIn { authRepository.githubSignInUrl().onSuccess(::openSignIn) }
            is AuthCallback.Error -> sendEffect(ProfileEffect.ShowMessage(ProfileMessage.SignInFailed))
        }
    }

    private fun linkGithub() {
        if (state.value.signingIn) {
            return
        }
        viewModelScope.launch {
            signingIn { authRepository.githubLinkUrl().onSuccess(::openSignIn) }
        }
    }

    private suspend fun <T> signingIn(action: suspend () -> DomainResult<T>) {
        setState { copy(signingIn = true) }
        action().onFailure { sendEffect(ProfileEffect.ShowMessage(ProfileMessage.SignInFailed)) }
        setState { copy(signingIn = false) }
    }

    private fun openSignIn(url: String) {
        sendEffect(ProfileEffect.OpenUrl(url))
    }

    private fun signOut() {
        if (state.value.signingOut) {
            return
        }
        setState { copy(signingOut = true) }
        viewModelScope.launch {
            authRepository.signOut().onFailure { sendEffect(ProfileEffect.ShowMessage(ProfileMessage.SignOutFailed)) }
            setState { copy(signingOut = false) }
        }
    }
}

private fun initialState(debugLinks: ProfileDebugLinks): ProfileUiState =
    ProfileUiState(
        showDebugMenu = debugLinks.debugMenu != null,
        showPanelInvite = debugLinks.panelInvite != null,
    )
