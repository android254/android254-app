package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.TalkField
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import kotlinx.datetime.YearMonth

/** One screen of the Submit a talk flow. Which screens a submission has depends on its format. */
enum class SubmitTalkStep {
    /** Step 1: the title, the format and the month. */
    Pitch,

    /** Step 2 of a panel: the panelists and the moderator. Replaces [Experience] for a panel. */
    PanelSpeakers,

    /** The abstract, the key takeaways, the level and the topics. */
    Content,

    /** Step 3 of a single talk: whether the speaker has spoken before. */
    Experience,

    /** The last step: optional links to the slide deck and a demo repo. Its primary action submits. */
    Materials,
}

enum class SubmitMode {
    NewTalk,
    Draft,
    EditSubmitted,
}

/** How the screen greets the viewer: by first name when a member is signed in, otherwise as "speaker". */
sealed interface Greeting {
    /**
     * A signed-in member.
     *
     * @property firstName the member's first name.
     * @property displayName the member's full display name, shown on their own panel row. Defaults to [firstName].
     */
    data class Named(
        val firstName: String,
        val displayName: String = firstName,
    ) : Greeting

    /** A guest or a signed-out viewer. */
    data object Anonymous : Greeting
}

/** The two material links the Materials step asks for. They are saved in this order, with blanks dropped. */
enum class MaterialLink {
    /** The slide deck. */
    SlideDeck,

    /** The demo repo. */
    DemoRepo,
}

/**
 * What the Submit a talk screen shows.
 *
 * @property loading true while the draft is being started or resumed.
 * @property error true when starting the draft failed. The screen offers Retry.
 * @property offline true when starting the draft failed because the server couldn't be reached.
 * @property currentStep the step on screen. It is one of [steps].
 * @property title the proposed title, at most 65 characters.
 * @property format the kind of session. A panel changes the steps.
 * @property abstract the summary, at most 600 characters.
 * @property takeaways the key takeaways, one to three entries. Blank entries are dropped when the draft is saved.
 * @property level the audience level, or null until the author picks one.
 * @property topics every topic the author can pick from.
 * @property selectedTopics the topics the talk covers.
 * @property topicsOnPitch true when the topics sit on the pitch step (the wide layout) rather than the content step. The
 *   Route sets it from the window width. Topics are then checked on the pitch step.
 * @property openMonths the months a talk can be for. Empty until they load, and when they can't be loaded.
 * @property preferredMonth the month the author would like to speak in, or null for any month.
 * @property priorSpeaking where and when the author spoke before. Blank when there is nothing to say.
 * @property isFirstTimeSpeaker whether the author has never spoken at a meetup.
 * @property slideDeckLink the link to the slide deck. Blank when there is none.
 * @property demoRepoLink the link to the demo repo. Blank when there is none.
 * @property ownRole the part the author plays on a panel.
 * @property invites the members invited to the panel, with each invite's role, status and whether it has been sent.
 * @property inviteFailed true when re-sending an invite failed. Cleared on the next retry.
 * @property inviteOffline true when that invite failed because the server couldn't be reached.
 * @property isReturningSpeaker true when the viewer has spoken at a meetup before.
 * @property greeting how the screen addresses the viewer: by first name when signed in, otherwise anonymous.
 * @property fieldErrors the fields the author must fix before moving on or submitting.
 * @property linkErrors the material links whose text is filled in but is not an http or https URL.
 * @property mode what the form is for, set from the opened talk's status.
 * @property hasUnsavedChanges true when an edit of a submitted talk differs from the version that was loaded.
 * @property showDiscardDialog true while the "Discard your changes?" dialog is on screen.
 * @property saving true while a save or submission is in flight. Buttons are disabled.
 */
data class SubmitTalkUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val offline: Boolean = false,
    val currentStep: SubmitTalkStep = SubmitTalkStep.Pitch,
    val title: String = "",
    val format: TalkFormat = TalkFormat.FullSession,
    val abstract: String = "",
    val takeaways: List<String> = listOf(""),
    val level: TalkLevel? = null,
    val topics: List<Topic> = emptyList(),
    val selectedTopics: List<Topic> = emptyList(),
    val topicsOnPitch: Boolean = false,
    val openMonths: List<YearMonth> = emptyList(),
    val preferredMonth: YearMonth? = null,
    val priorSpeaking: String = "",
    val isFirstTimeSpeaker: Boolean = false,
    val slideDeckLink: String = "",
    val demoRepoLink: String = "",
    val ownRole: PanelRole = PanelRole.Panelist,
    val invites: List<PanelInvite> = emptyList(),
    val inviteFailed: Boolean = false,
    val inviteOffline: Boolean = false,
    val isReturningSpeaker: Boolean = false,
    val greeting: Greeting = Greeting.Anonymous,
    val fieldErrors: Set<TalkField> = emptySet(),
    val linkErrors: Set<MaterialLink> = emptySet(),
    val mode: SubmitMode = SubmitMode.NewTalk,
    val hasUnsavedChanges: Boolean = false,
    val showDiscardDialog: Boolean = false,
    val saving: Boolean = false,
) {
    /** The steps this submission goes through, in order. A panel has [SubmitTalkStep.PanelSpeakers] and no [SubmitTalkStep.Experience]. */
    val steps: List<SubmitTalkStep>
        get() =
            if (format == TalkFormat.Panel) {
                PANEL_STEPS
            } else {
                SINGLE_TALK_STEPS
            }

    private companion object {
        val PANEL_STEPS = listOf(SubmitTalkStep.Pitch, SubmitTalkStep.PanelSpeakers, SubmitTalkStep.Content, SubmitTalkStep.Materials)
        val SINGLE_TALK_STEPS = listOf(SubmitTalkStep.Pitch, SubmitTalkStep.Content, SubmitTalkStep.Experience, SubmitTalkStep.Materials)
    }
}

/** What the Submit a talk screen sends in. */
sealed interface SubmitTalkEvent {
    /** The title was edited. */
    data class TitleChanged(
        val title: String,
    ) : SubmitTalkEvent

    /** A format card was picked. */
    data class FormatSelected(
        val format: TalkFormat,
    ) : SubmitTalkEvent

    data class MonthSelected(
        val month: YearMonth?,
    ) : SubmitTalkEvent

    /** The abstract was edited. */
    data class AbstractChanged(
        val abstract: String,
    ) : SubmitTalkEvent

    /** The takeaway at [index] was edited. */
    data class TakeawayChanged(
        val index: Int,
        val text: String,
    ) : SubmitTalkEvent

    /** "Add a takeaway" was tapped. */
    data object TakeawayAdded : SubmitTalkEvent

    /** The takeaway at [index] was removed. */
    data class TakeawayRemoved(
        val index: Int,
    ) : SubmitTalkEvent

    /** An audience level was picked. */
    data class LevelSelected(
        val level: TalkLevel,
    ) : SubmitTalkEvent

    /** A topic chip was tapped, which selects it or clears it. */
    data class TopicToggled(
        val topic: Topic,
    ) : SubmitTalkEvent

    /** The window's width decided where the topics sit: on the pitch step when [onPitch] is true, otherwise on the content step. */
    data class TopicsPlacementChanged(
        val onPitch: Boolean,
    ) : SubmitTalkEvent

    /** The experience card was picked: "Not yet" is true, "Yes, I have" is false. */
    data class FirstTimeSpeakerSelected(
        val isFirstTimeSpeaker: Boolean,
    ) : SubmitTalkEvent

    /** Where and when the author spoke before was edited. */
    data class PriorSpeakingChanged(
        val text: String,
    ) : SubmitTalkEvent

    /** The slide deck link was edited. */
    data class SlideDeckLinkChanged(
        val url: String,
    ) : SubmitTalkEvent

    /** The demo repo link was edited. */
    data class DemoRepoLinkChanged(
        val url: String,
    ) : SubmitTalkEvent

    /** The author picked their own role on the panel. */
    data class OwnRoleChanged(
        val role: PanelRole,
    ) : SubmitTalkEvent

    /** Retry was tapped on the invite to [memberId] that failed: invite the member again with the same role. */
    data class RetryInvite(
        val memberId: MemberId,
    ) : SubmitTalkEvent

    /** "Invite a speaker" was tapped: save the draft, then open the invite sheet. */
    data object OpenInviteSheet : SubmitTalkEvent

    /** The invite sheet sent an invite: read the panel again so the list shows it. */
    data object InvitesChanged : SubmitTalkEvent

    /** Back was tapped: go to the previous step, or leave on the first. */
    data object Back : SubmitTalkEvent

    /** Continue was tapped: check the step, save the draft and advance. */
    data object Continue : SubmitTalkEvent

    /** Save draft was tapped. */
    data object SaveDraft : SubmitTalkEvent

    /** Submit was tapped on the last step. */
    data object Submit : SubmitTalkEvent

    data object CancelClicked : SubmitTalkEvent

    data object KeepEditingClicked : SubmitTalkEvent

    data object DiscardClicked : SubmitTalkEvent

    /** Retry was tapped after the draft failed to start. */
    data object Retry : SubmitTalkEvent
}

/** What the Submit a talk screen does once, outside its state. */
sealed interface SubmitTalkEffect {
    /** Leave the flow. */
    data object Close : SubmitTalkEffect

    /**
     * Open the invite sheet for the saved draft.
     *
     * @property submissionId the panel submission to invite to.
     */
    data class OpenInviteSheet(
        val submissionId: TalkSubmissionId,
    ) : SubmitTalkEffect

    data class ReplaceWith(
        val key: NavKey,
    ) : SubmitTalkEffect

    /** Show a toast.
     *
     * @property message which toast to show.
     */
    data class ShowToast(
        val message: SubmitTalkMessage,
    ) : SubmitTalkEffect

    /**
     * The talk was submitted. The Route pops the form and then pushes Talk details, because core/navigation has no replace API.
     *
     * @property submissionId the submission that was submitted.
     */
    data class OpenDetails(
        val submissionId: TalkSubmissionId,
    ) : SubmitTalkEffect
}

/** The toasts the Submit a talk flow can show. The screen turns each into its text. */
enum class SubmitTalkMessage {
    /** The draft was saved. Sent once per successful save, so the toast shows every time. */
    DraftSaved,

    /** A draft could not be saved. The edits are kept. */
    SaveFailed,

    /** The talk could not be submitted. The edits are kept. */
    SubmitFailed,

    /** The talk was submitted and the server has it. */
    Submitted,

    /** The talk was submitted, but it is stored on this device and waits to be sent. */
    SubmittedQueued,

    ChangesSaved,

    ChangesSaveFailed,
}
