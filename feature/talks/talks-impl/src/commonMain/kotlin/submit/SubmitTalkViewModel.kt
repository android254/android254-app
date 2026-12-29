package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.firstName
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.TalkField
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.talks.api.TalkDetailsKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Drives the Submit a talk flow: starts or resumes the viewer's draft, checks each step before the author moves on,
 * saves drafts, and submits the talk for review.
 *
 * @param submissionId the draft to open, or null to start a new one.
 * @param talks the viewer's talk submissions.
 * @param topics the topics the author can pick from.
 * @param members the signed-in member, whose first name greets the author.
 * @param analytics records the draft saves and the submission.
 */
class SubmitTalkViewModel(
    private val submissionId: TalkSubmissionId?,
    private val talks: TalkSubmissionRepository,
    private val topics: TopicRepository,
    private val members: MemberRepository,
    private val analytics: Analytics,
) : Android254ViewModel<SubmitTalkUiState, SubmitTalkEvent, SubmitTalkEffect>(SubmitTalkUiState()) {
    /** The submission being edited, which holds the fields the form doesn't show. Null until the draft starts. */
    private var draft: TalkSubmission? = null

    /** Watches the stored submission so the panel's invites, and whether each was sent, stay current. */
    private var invitesJob: Job? = null

    private var baseline: TalkSubmission? = null

    init {
        load()
        viewModelScope.launch {
            topics.observeTopics().collect { list -> setState { copy(topics = list) } }
        }
        viewModelScope.launch {
            members.observeMe().collect { result -> setState { copy(greeting = result.greeting()) } }
        }
    }

    override fun onEvent(event: SubmitTalkEvent) {
        handle(event)
        refreshUnsavedChanges()
    }

    private fun refreshUnsavedChanges() {
        setState {
            val loaded = baseline
            val changed = mode == SubmitMode.EditSubmitted && loaded != null && toSubmission(loaded) != loaded
            if (changed == hasUnsavedChanges) {
                this
            } else {
                copy(hasUnsavedChanges = changed)
            }
        }
    }

    private fun handle(event: SubmitTalkEvent) {
        when (event) {
            is SubmitTalkEvent.TitleChanged -> {
                setState { copy(title = event.title.take(TITLE_MAX), fieldErrors = fieldErrors - TalkField.Title) }
            }

            is SubmitTalkEvent.FormatSelected -> {
                setState { copy(format = event.format) }
            }

            is SubmitTalkEvent.MonthSelected -> {
                setState { copy(preferredMonth = event.month, fieldErrors = fieldErrors - TalkField.PreferredMonth) }
            }

            is SubmitTalkEvent.AbstractChanged -> {
                setState { copy(abstract = event.abstract.take(ABSTRACT_MAX), fieldErrors = fieldErrors - TalkField.Abstract) }
            }

            is SubmitTalkEvent.TakeawayChanged -> {
                setState {
                    copy(
                        takeaways = takeaways.replaceAt(event.index, event.text),
                        fieldErrors = fieldErrors - TalkField.Outline,
                    )
                }
            }

            SubmitTalkEvent.TakeawayAdded -> {
                setState {
                    if (takeaways.size < MAX_TAKEAWAYS) {
                        copy(takeaways = takeaways + "")
                    } else {
                        this
                    }
                }
            }

            is SubmitTalkEvent.TakeawayRemoved -> {
                setState {
                    if (takeaways.size > 1) {
                        copy(takeaways = takeaways.filterIndexed { i, _ -> i != event.index })
                    } else {
                        this
                    }
                }
            }

            is SubmitTalkEvent.LevelSelected -> {
                setState { copy(level = event.level, fieldErrors = fieldErrors - TalkField.Level) }
            }

            is SubmitTalkEvent.TopicToggled -> {
                setState {
                    val full = event.topic !in selectedTopics && selectedTopics.size >= MAX_TOPICS
                    if (full) {
                        this
                    } else {
                        val updated =
                            if (event.topic in selectedTopics) {
                                selectedTopics - event.topic
                            } else {
                                selectedTopics + event.topic
                            }
                        val errors =
                            if (updated.isEmpty()) {
                                fieldErrors
                            } else {
                                fieldErrors - TalkField.Topics
                            }
                        copy(selectedTopics = updated, fieldErrors = errors)
                    }
                }
            }

            is SubmitTalkEvent.TopicsPlacementChanged -> {
                setState { copy(topicsOnPitch = event.onPitch) }
            }

            is SubmitTalkEvent.FirstTimeSpeakerSelected -> {
                setState { copy(isFirstTimeSpeaker = event.isFirstTimeSpeaker) }
            }

            is SubmitTalkEvent.PriorSpeakingChanged -> {
                setState { copy(priorSpeaking = event.text) }
            }

            is SubmitTalkEvent.SlideDeckLinkChanged -> {
                setState { copy(slideDeckLink = event.url, linkErrors = linkErrors - MaterialLink.SlideDeck) }
            }

            is SubmitTalkEvent.DemoRepoLinkChanged -> {
                setState { copy(demoRepoLink = event.url, linkErrors = linkErrors - MaterialLink.DemoRepo) }
            }

            is SubmitTalkEvent.OwnRoleChanged -> {
                setState { copy(ownRole = event.role, fieldErrors = fieldErrors - TalkField.Moderator) }
            }

            is SubmitTalkEvent.RetryInvite -> {
                retryInvite(event.memberId)
            }

            SubmitTalkEvent.OpenInviteSheet -> {
                openInviteSheet()
            }

            SubmitTalkEvent.InvitesChanged -> {
                observeInvites()
            }

            SubmitTalkEvent.Back -> {
                back()
            }

            SubmitTalkEvent.CancelClicked -> {
                leave()
            }

            SubmitTalkEvent.KeepEditingClicked -> {
                setState { copy(showDiscardDialog = false) }
            }

            SubmitTalkEvent.DiscardClicked -> {
                setState { copy(showDiscardDialog = false) }
                sendEffect(SubmitTalkEffect.Close)
            }

            SubmitTalkEvent.Continue -> {
                continueStep()
            }

            SubmitTalkEvent.SaveDraft -> {
                saveDraft()
            }

            SubmitTalkEvent.Submit -> {
                submit()
            }

            SubmitTalkEvent.Retry -> {
                load()
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            talks.openMonths().onSuccess { months -> setState { copy(openMonths = months) } }
        }
        viewModelScope.launch {
            setState { copy(loading = true, error = false) }
            when (val result = talks.startSubmission(submissionId)) {
                is DomainResult.Success -> {
                    val start = result.value
                    val status = start.draft.status
                    if (status is TalkSubmissionStatus.Accepted || status is TalkSubmissionStatus.Declined) {
                        sendEffect(SubmitTalkEffect.ReplaceWith(TalkDetailsKey(start.draft.id.value)))
                        return@launch
                    }
                    draft = start.draft
                    val mode =
                        when {
                            status is TalkSubmissionStatus.Submitted -> SubmitMode.EditSubmitted
                            submissionId == null -> SubmitMode.NewTalk
                            else -> SubmitMode.Draft
                        }
                    setState {
                        withDraft(start.draft)
                            .copy(loading = false, error = false, isReturningSpeaker = start.isReturningSpeaker, mode = mode)
                            .also { baseline = it.toSubmission(start.draft) }
                    }
                    observeInvites()
                }

                is DomainResult.Failure -> {
                    setState { copy(loading = false, error = true, offline = result.error == DomainError.Network) }
                }
            }
        }
    }

    /** Reads the stored submission's invites into the state. A draft that isn't stored yet has none, so a failure is ignored. */
    private fun observeInvites() {
        val id = draft?.id ?: return
        invitesJob?.cancel()
        invitesJob =
            viewModelScope.launch {
                talks.observeSubmission(id).collect { result ->
                    if (result is DomainResult.Success) {
                        val panelists = result.value.panelists
                        draft = draft?.copy(panelists = panelists)
                        setState {
                            copy(invites = panelists, fieldErrors = fieldErrors - TalkField.Panelists - TalkField.Moderator)
                        }
                    }
                }
            }
    }

    /** Saves the draft so the submission exists on the server, then asks the screen to open the invite sheet. */
    private fun openInviteSheet() {
        val snapshot = state.value
        if (snapshot.saving || draft == null) {
            return
        }
        if (snapshot.mode == SubmitMode.EditSubmitted) {
            draft?.let { sendEffect(SubmitTalkEffect.OpenInviteSheet(it.id)) }
            return
        }
        viewModelScope.launch {
            setState { copy(saving = true) }
            when (val result = save(snapshot)) {
                is DomainResult.Success -> {
                    setState { copy(saving = false) }
                    observeInvites()
                    sendEffect(SubmitTalkEffect.OpenInviteSheet(result.value.id))
                }

                is DomainResult.Failure -> {
                    failSave()
                }
            }
        }
    }

    /** Invites the member of a failed invite again, with the role that invite had. */
    private fun retryInvite(memberId: MemberId) {
        val id = draft?.id ?: return
        val invite = state.value.invites.firstOrNull { it.member.id == memberId } ?: return
        viewModelScope.launch {
            setState { copy(inviteFailed = false) }
            val result = talks.invitePanelist(id, memberId, invite.role)
            analytics.track(PANELIST_INVITED, mapOf("role" to invite.role.name, "result" to result.trackedResult()))
            when (result) {
                is DomainResult.Success -> {
                    observeInvites()
                }

                is DomainResult.Failure -> {
                    setState { copy(inviteFailed = true, inviteOffline = result.error == DomainError.Network) }
                }
            }
        }
    }

    private fun back() {
        val state = state.value
        val index = state.steps.indexOf(state.currentStep)
        if (index <= 0) {
            leave()
        } else {
            setState { copy(currentStep = steps[index - 1], fieldErrors = emptySet(), linkErrors = emptySet()) }
        }
    }

    private fun leave() {
        if (state.value.hasUnsavedChanges) {
            setState { copy(showDiscardDialog = true) }
        } else {
            sendEffect(SubmitTalkEffect.Close)
        }
    }

    private fun continueStep() {
        val snapshot = state.value
        if (snapshot.currentStep == snapshot.steps.last()) {
            // The last step's primary is Submit, so a Continue there submits rather than being dropped.
            submit()
            return
        }
        if (snapshot.saving || draft == null) {
            return
        }
        val errors = snapshot.stepErrors(snapshot.currentStep, draft ?: return)
        if (errors.fields.isNotEmpty() || errors.links.isNotEmpty()) {
            setState { copy(fieldErrors = errors.fields, linkErrors = errors.links) }
            return
        }
        val next = snapshot.steps.getOrNull(snapshot.steps.indexOf(snapshot.currentStep) + 1) ?: return
        if (snapshot.mode == SubmitMode.EditSubmitted) {
            setState { copy(currentStep = next, fieldErrors = emptySet(), linkErrors = emptySet()) }
            return
        }
        viewModelScope.launch {
            setState { copy(saving = true, fieldErrors = emptySet(), linkErrors = emptySet()) }
            when (val result = save(snapshot)) {
                is DomainResult.Success -> {
                    setState { copy(saving = false, currentStep = next) }
                    sendEffect(SubmitTalkEffect.ShowToast(SubmitTalkMessage.DraftSaved))
                }

                is DomainResult.Failure -> {
                    failSave()
                }
            }
        }
    }

    private fun saveDraft() {
        val snapshot = state.value
        if (snapshot.saving || draft == null || snapshot.mode == SubmitMode.EditSubmitted) {
            return
        }
        if (snapshot.title.isBlank()) {
            setState { copy(currentStep = SubmitTalkStep.Pitch, fieldErrors = setOf(TalkField.Title), linkErrors = emptySet()) }
            return
        }
        viewModelScope.launch {
            setState { copy(saving = true) }
            when (save(snapshot)) {
                is DomainResult.Success -> {
                    setState { copy(saving = false) }
                    sendEffect(SubmitTalkEffect.ShowToast(SubmitTalkMessage.DraftSaved))
                    sendEffect(SubmitTalkEffect.Close)
                }

                is DomainResult.Failure -> {
                    failSave()
                }
            }
        }
    }

    private fun submit() {
        val snapshot = state.value
        if (snapshot.saving || draft == null || snapshot.currentStep != snapshot.steps.last()) {
            return
        }
        val errors = snapshot.stepErrors(snapshot.currentStep, draft ?: return)
        if (errors.links.isNotEmpty()) {
            setState { copy(linkErrors = errors.links) }
            return
        }
        if (snapshot.mode == SubmitMode.EditSubmitted) {
            saveChanges(snapshot)
            return
        }
        viewModelScope.launch {
            setState { copy(saving = true, fieldErrors = emptySet(), linkErrors = emptySet()) }
            // Submit acts on the stored draft, so the latest edits are saved first.
            val saved = save(snapshot)
            if (saved is DomainResult.Failure) {
                failSave()
                return@launch
            }
            val id = (saved as DomainResult.Success).value.id
            when (val result = talks.submit(id)) {
                is DomainResult.Success -> {
                    draft = result.value
                    analytics.track(TALK_SUBMITTED, mapOf("format" to snapshot.format.name))
                    setState { copy(saving = false) }
                    val message =
                        if (result.value.sync is SyncStatus.Pending) {
                            SubmitTalkMessage.SubmittedQueued
                        } else {
                            SubmitTalkMessage.Submitted
                        }
                    sendEffect(SubmitTalkEffect.ShowToast(message))
                    sendEffect(SubmitTalkEffect.OpenDetails(result.value.id))
                }

                is DomainResult.Failure -> {
                    val error = result.error
                    val field = (error as? DomainError.Validation)?.field?.let(::talkFieldNamed)
                    if (field == null) {
                        failSubmit()
                    } else {
                        setState {
                            copy(
                                saving = false,
                                currentStep = field.stepIn(steps, topicsOnPitch),
                                fieldErrors = setOf(field),
                                linkErrors = emptySet(),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun saveChanges(snapshot: SubmitTalkUiState) {
        val base = draft ?: return
        viewModelScope.launch {
            setState { copy(saving = true, fieldErrors = emptySet(), linkErrors = emptySet()) }
            talks
                .saveChanges(snapshot.toSubmission(base))
                .onSuccess { saved ->
                    draft = saved
                    baseline = snapshot.toSubmission(saved)
                    setState { copy(saving = false, hasUnsavedChanges = false) }
                    sendEffect(SubmitTalkEffect.ShowToast(SubmitTalkMessage.ChangesSaved))
                    sendEffect(SubmitTalkEffect.ReplaceWith(TalkDetailsKey(saved.id.value)))
                }.onFailure { error ->
                    val field = (error as? DomainError.Validation)?.field?.let(::talkFieldNamed)
                    if (field == null) {
                        setState { copy(saving = false) }
                        sendEffect(SubmitTalkEffect.ShowToast(SubmitTalkMessage.ChangesSaveFailed))
                    } else {
                        setState {
                            copy(saving = false, currentStep = field.stepIn(steps, topicsOnPitch), fieldErrors = setOf(field))
                        }
                    }
                }
        }
    }

    /** Saves [snapshot] as the draft and tracks the save. Updates the stored draft from the result. */
    private suspend fun save(snapshot: SubmitTalkUiState): DomainResult<TalkSubmission> {
        val base = draft ?: return DomainResult.Failure(DomainError.Unknown(message = "The draft has not started"))
        val result = talks.saveDraft(snapshot.toSubmission(base))
        if (result is DomainResult.Success) {
            draft = result.value
            analytics.track(DRAFT_SAVED)
        }
        return result
    }

    private fun failSave() {
        setState { copy(saving = false) }
        sendEffect(SubmitTalkEffect.ShowToast(SubmitTalkMessage.SaveFailed))
    }

    private fun failSubmit() {
        setState { copy(saving = false) }
        sendEffect(SubmitTalkEffect.ShowToast(SubmitTalkMessage.SubmitFailed))
    }

    private companion object {
        const val TITLE_MAX = 65
        const val ABSTRACT_MAX = 600
        const val MAX_TAKEAWAYS = 3
        const val MAX_TOPICS = 3
        const val DRAFT_SAVED = "talk_draft_saved"
        const val TALK_SUBMITTED = "talk_submitted"
        const val PANELIST_INVITED = "panelist_invited"
    }
}

/** A link that starts with http:// or https:// and has no spaces after it. */
private val HTTP_URL = Regex("^https?://\\S+$", RegexOption.IGNORE_CASE)

/** The fields and links of one step that fail the check, so Continue can show them. */
private data class StepErrors(
    val fields: Set<TalkField>,
    val links: Set<MaterialLink>,
)

/** Checks the fields the current [step] owns. [base] is the draft, whose invites the panel rule counts. */
private fun SubmitTalkUiState.stepErrors(
    step: SubmitTalkStep,
    base: TalkSubmission,
): StepErrors =
    when (step) {
        SubmitTalkStep.Pitch -> {
            StepErrors(
                fields =
                    buildSet {
                        if (title.isBlank()) {
                            add(TalkField.Title)
                        }
                        if (monthHasClosed()) {
                            add(TalkField.PreferredMonth)
                        }
                        if (topicsOnPitch && selectedTopics.isEmpty()) {
                            add(TalkField.Topics)
                        }
                    },
                links = emptySet(),
            )
        }

        SubmitTalkStep.Content -> {
            StepErrors(
                fields =
                    buildSet {
                        if (abstract.isBlank()) {
                            add(TalkField.Abstract)
                        }
                        if (takeaways.none { it.isNotBlank() }) {
                            add(TalkField.Outline)
                        }
                        if (level == null) {
                            add(TalkField.Level)
                        }
                        if (!topicsOnPitch && selectedTopics.isEmpty()) {
                            add(TalkField.Topics)
                        }
                    },
                links = emptySet(),
            )
        }

        SubmitTalkStep.Materials -> {
            StepErrors(
                fields = emptySet(),
                links =
                    buildSet {
                        if (slideDeckLink.isNotBlank() && !slideDeckLink.trim().matches(HTTP_URL)) {
                            add(MaterialLink.SlideDeck)
                        }
                        if (demoRepoLink.isNotBlank() && !demoRepoLink.trim().matches(HTTP_URL)) {
                            add(MaterialLink.DemoRepo)
                        }
                    },
            )
        }

        SubmitTalkStep.PanelSpeakers -> {
            val panelFields = setOf(TalkField.Panelists, TalkField.Moderator)
            StepErrors(fields = toSubmission(base).missingFields().intersect(panelFields), links = emptySet())
        }

        SubmitTalkStep.Experience -> {
            StepErrors(fields = emptySet(), links = emptySet())
        }
    }

private fun SubmitTalkUiState.monthHasClosed(): Boolean = mode != SubmitMode.EditSubmitted && preferredMonth != null && openMonths.isNotEmpty() && preferredMonth !in openMonths

/**
 * The form fields written onto [base], the submission the draft started from. Blank takeaways are dropped. Material links keep
 * their slot: slide deck is index 0 and demo repo index 1, so a blank slide deck stays blank (trailing blanks are dropped).
 */
private fun SubmitTalkUiState.toSubmission(base: TalkSubmission): TalkSubmission =
    base.copy(
        title = title.trim(),
        format = format,
        abstract = abstract.trim(),
        outline = takeaways.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n"),
        level = level,
        topics = selectedTopics,
        priorSpeaking = priorSpeaking.trim(),
        isFirstTimeSpeaker = isFirstTimeSpeaker,
        ownRole = ownRole,
        preferredMonth = preferredMonth,
        materialLinks = listOf(slideDeckLink, demoRepoLink).map { it.trim() }.dropLastWhile { it.isEmpty() },
    )

/** The form fields filled from a draft that was started or resumed. Takeaways come from the outline, one per line. */
private fun SubmitTalkUiState.withDraft(draft: TalkSubmission): SubmitTalkUiState =
    copy(
        currentStep = SubmitTalkStep.Pitch,
        title = draft.title,
        format = draft.format,
        abstract = draft.abstract,
        takeaways =
            draft.outline
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .ifEmpty { listOf("") },
        level = draft.level,
        selectedTopics = draft.topics,
        priorSpeaking = draft.priorSpeaking,
        isFirstTimeSpeaker = draft.isFirstTimeSpeaker,
        ownRole = draft.ownRole,
        preferredMonth = draft.preferredMonth,
        invites = draft.panelists,
        inviteFailed = false,
        slideDeckLink = draft.materialLinks.getOrElse(0) { "" },
        demoRepoLink = draft.materialLinks.getOrElse(1) { "" },
        fieldErrors = emptySet(),
        linkErrors = emptySet(),
    )

/** A signed-in member is greeted by first name. A guest, a signed-out viewer or a member without a name is anonymous. */
private fun DomainResult<Member>.greeting(): Greeting =
    when (this) {
        is DomainResult.Success -> {
            value.firstName.takeIf { it.isNotBlank() }?.let { Greeting.Named(firstName = it, displayName = value.displayName.trim()) }
                ?: Greeting.Anonymous
        }

        is DomainResult.Failure -> {
            Greeting.Anonymous
        }
    }

/** The result tracked for an invite: "success" or "failure". */
private fun DomainResult<PanelInvite>.trackedResult(): String =
    when (this) {
        is DomainResult.Success -> "success"
        is DomainResult.Failure -> "failure"
    }

/** The step that owns this field. Panel fields belong to the panel speakers step. */
private fun TalkField.stepIn(
    steps: List<SubmitTalkStep>,
    topicsOnPitch: Boolean,
): SubmitTalkStep {
    val step =
        when (this) {
            TalkField.Title, TalkField.PreferredMonth -> {
                SubmitTalkStep.Pitch
            }

            TalkField.Topics -> {
                if (topicsOnPitch) {
                    SubmitTalkStep.Pitch
                } else {
                    SubmitTalkStep.Content
                }
            }

            TalkField.Abstract, TalkField.Outline, TalkField.Level -> {
                SubmitTalkStep.Content
            }

            TalkField.Panelists, TalkField.Moderator -> {
                SubmitTalkStep.PanelSpeakers
            }
        }
    return if (step in steps) {
        step
    } else {
        steps.first()
    }
}

/**
 * The field a backend validation names. The repository reports topics as `topicIds`; `topics` is accepted too, since the
 * test fake uses the enum name.
 */
private fun talkFieldNamed(name: String): TalkField? =
    when (name) {
        "title" -> TalkField.Title
        "abstract" -> TalkField.Abstract
        "outline" -> TalkField.Outline
        "level" -> TalkField.Level
        "topicIds", "topics" -> TalkField.Topics
        "panelists" -> TalkField.Panelists
        "moderator" -> TalkField.Moderator
        "preferredMonth" -> TalkField.PreferredMonth
        else -> null
    }

private fun List<String>.replaceAt(
    index: Int,
    value: String,
): List<String> =
    mapIndexed { i, old ->
        if (i == index) {
            value
        } else {
            old
        }
    }
