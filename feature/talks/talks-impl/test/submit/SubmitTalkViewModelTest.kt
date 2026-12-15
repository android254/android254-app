package ke.kotlinke.android254.feature.talks.impl.submit

import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.TalkField
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubmitTalkViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a signed-in member is greeted by first name`() =
        runTest {
            val amina = Fixtures.me.copy(displayName = "Amina Yusuf")
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), members = listOf(amina))

            assertEquals(Greeting.Named(firstName = "Amina", displayName = "Amina Yusuf"), viewModel.state.value.greeting)
        }

    @Test
    fun `a guest is greeted anonymously`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), session = FakeSession(AuthDomain.Guest))

            assertEquals(Greeting.Anonymous, viewModel.state.value.greeting)
        }

    @Test
    fun `a resumed draft fills the form`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())

            val state = viewModel.state.value
            assertFalse(state.loading)
            assertEquals("Previews that earn their place", state.title)
            assertEquals(TalkFormat.FullSession, state.format)
            assertEquals(listOf(""), state.takeaways)
            assertTrue(state.isFirstTimeSpeaker)
            assertEquals(Fixtures.talkSubmissions.first().topics, state.selectedTopics)
        }

    @Test
    fun `only the demo repo filled saves and resumes in the demo repo field`() =
        runTest {
            val draft = Fixtures.talkSubmissions.first().copy(materialLinks = emptyList())
            val talks = FakeTalkSubmissionRepository(FakeSession(), submissions = listOf(draft))
            val viewModel = viewModel(draft = draft, talks = talks)

            viewModel.onEvent(SubmitTalkEvent.DemoRepoLinkChanged("https://github.com/amina/demo"))
            viewModel.onEvent(SubmitTalkEvent.SaveDraft)
            val resumed = viewModel(draft = talks.saved(draft)).state.value

            assertEquals("", resumed.slideDeckLink)
            assertEquals("https://github.com/amina/demo", resumed.demoRepoLink)
        }

    @Test
    fun `both material links filled round-trip into their own fields`() =
        runTest {
            val draft = Fixtures.talkSubmissions.first().copy(materialLinks = emptyList())
            val talks = FakeTalkSubmissionRepository(FakeSession(), submissions = listOf(draft))
            val viewModel = viewModel(draft = draft, talks = talks)

            viewModel.onEvent(SubmitTalkEvent.SlideDeckLinkChanged("https://speakerdeck.com/amina/zero-recomposition"))
            viewModel.onEvent(SubmitTalkEvent.DemoRepoLinkChanged("https://github.com/amina/demo"))
            viewModel.onEvent(SubmitTalkEvent.SaveDraft)
            val resumed = viewModel(draft = talks.saved(draft)).state.value

            assertEquals("https://speakerdeck.com/amina/zero-recomposition", resumed.slideDeckLink)
            assertEquals("https://github.com/amina/demo", resumed.demoRepoLink)
        }

    @Test
    fun `both material links blank round-trip as blank`() =
        runTest {
            val draft = Fixtures.talkSubmissions.first().copy(materialLinks = emptyList())
            val talks = FakeTalkSubmissionRepository(FakeSession(), submissions = listOf(draft))
            val viewModel = viewModel(draft = draft, talks = talks)

            viewModel.onEvent(SubmitTalkEvent.SaveDraft)
            val resumed = viewModel(draft = talks.saved(draft)).state.value

            assertEquals("", resumed.slideDeckLink)
            assertEquals("", resumed.demoRepoLink)
        }

    @Test
    fun `starting with no talk chosen opens a blank new draft even when a draft exists`() =
        runTest {
            val talks = FakeTalkSubmissionRepository(FakeSession(), submissions = listOf(Fixtures.talkSubmissions.first()))
            val viewModel =
                SubmitTalkViewModel(
                    submissionId = null,
                    talks = talks,
                    topics = FakeTopicRepository(FakeSession()),
                    members = FakeMemberRepository(FakeSession(), members = Fixtures.members),
                    analytics = RecordingAnalytics(),
                )

            assertEquals("", viewModel.state.value.title)
        }

    @Test
    fun `a given draft id opens that draft with its fields`() =
        runTest {
            val chosen = Fixtures.talkSubmissions.first()
            val other = chosen.copy(id = TalkSubmissionId("other-draft"), title = "Another talk")
            val talks = FakeTalkSubmissionRepository(FakeSession(), submissions = listOf(other, chosen))
            val viewModel =
                SubmitTalkViewModel(
                    submissionId = chosen.id,
                    talks = talks,
                    topics = FakeTopicRepository(FakeSession()),
                    members = FakeMemberRepository(FakeSession(), members = Fixtures.members),
                    analytics = RecordingAnalytics(),
                )

            assertEquals(chosen.title, viewModel.state.value.title)
        }

    @Test
    fun `a failed start shows the error state, and retry starts the draft again`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), conditions = conditions)
            assertTrue(viewModel.state.value.error)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(SubmitTalkEvent.Retry)

            assertFalse(viewModel.state.value.error)
            assertEquals("Previews that earn their place", viewModel.state.value.title)
        }

    @Test
    fun `continue with a blank title shows the title error and stays on the first step`() =
        runTest {
            val viewModel = viewModel(draft = blankDraft())

            viewModel.onEvent(SubmitTalkEvent.Continue)

            assertEquals(setOf(TalkField.Title), viewModel.state.value.fieldErrors)
            assertEquals(SubmitTalkStep.Pitch, viewModel.state.value.currentStep)
        }

    @Test
    fun `with topics on the pitch, continue without topics shows the topics error on step 1`() =
        runTest {
            val viewModel = viewModel(draft = blankDraft())
            viewModel.onEvent(SubmitTalkEvent.TopicsPlacementChanged(onPitch = true))
            viewModel.onEvent(SubmitTalkEvent.TitleChanged("Zero-recomposition UI"))

            viewModel.onEvent(SubmitTalkEvent.Continue)

            assertEquals(setOf(TalkField.Topics), viewModel.state.value.fieldErrors)
            assertEquals(SubmitTalkStep.Pitch, viewModel.state.value.currentStep)
        }

    @Test
    fun `with topics on the pitch, step 2 does not require them`() =
        runTest {
            val viewModel = viewModel(draft = blankDraft())
            viewModel.onEvent(SubmitTalkEvent.TopicsPlacementChanged(onPitch = true))
            viewModel.onEvent(SubmitTalkEvent.TitleChanged("Zero-recomposition UI"))
            viewModel.onEvent(
                SubmitTalkEvent.TopicToggled(
                    viewModel.state.value.topics
                        .first(),
                ),
            )
            viewModel.onEvent(SubmitTalkEvent.Continue)
            viewModel.onEvent(SubmitTalkEvent.AbstractChanged("An abstract"))
            viewModel.onEvent(SubmitTalkEvent.TakeawayChanged(0, "One thing to take home"))
            viewModel.onEvent(SubmitTalkEvent.LevelSelected(TalkLevel.Beginner))
            viewModel.onEvent(
                SubmitTalkEvent.TopicToggled(
                    viewModel.state.value.topics
                        .first(),
                ),
            )

            viewModel.onEvent(SubmitTalkEvent.Continue)

            assertEquals(emptySet(), viewModel.state.value.fieldErrors)
            assertEquals(SubmitTalkStep.Experience, viewModel.state.value.currentStep)
        }

    @Test
    fun `a fourth topic is refused`() =
        runTest {
            val viewModel = viewModel(draft = blankDraft())
            val topics = viewModel.state.value.topics
            topics.take(4).forEach { viewModel.onEvent(SubmitTalkEvent.TopicToggled(it)) }

            assertEquals(topics.take(3), viewModel.state.value.selectedTopics)
        }

    @Test
    fun `save draft sends the draft saved toast and tracks the save`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), analytics = analytics)

            viewModel.onEvent(SubmitTalkEvent.SaveDraft)

            assertEquals(SubmitTalkEffect.ShowToast(SubmitTalkMessage.DraftSaved), viewModel.effects.flow.first())
            assertEquals(listOf(Tracked("talk_draft_saved", emptyMap())), analytics.events)
        }

    @Test
    fun `every successful save sends the draft saved toast, even with no edit in between`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())

            viewModel.onEvent(SubmitTalkEvent.SaveDraft)
            viewModel.onEvent(SubmitTalkEvent.SaveDraft)

            val toasts =
                viewModel.effects.flow
                    .take(2)
                    .toList()
            assertEquals(
                listOf(SubmitTalkEffect.ShowToast(SubmitTalkMessage.DraftSaved), SubmitTalkEffect.ShowToast(SubmitTalkMessage.DraftSaved)),
                toasts,
            )
        }

    @Test
    fun `switching to a panel changes the steps`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())

            viewModel.onEvent(SubmitTalkEvent.FormatSelected(TalkFormat.Panel))
            assertEquals(
                listOf(SubmitTalkStep.Pitch, SubmitTalkStep.PanelSpeakers, SubmitTalkStep.Content, SubmitTalkStep.Materials),
                viewModel.state.value.steps,
            )

            viewModel.onEvent(SubmitTalkEvent.FormatSelected(TalkFormat.Workshop))
            assertEquals(
                listOf(SubmitTalkStep.Pitch, SubmitTalkStep.Content, SubmitTalkStep.Experience, SubmitTalkStep.Materials),
                viewModel.state.value.steps,
            )
        }

    @Test
    fun `a failed save keeps the edits and shows a toast`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), conditions = conditions)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(SubmitTalkEvent.TitleChanged("A new title"))
            viewModel.onEvent(SubmitTalkEvent.SaveDraft)

            assertEquals("A new title", viewModel.state.value.title)
            assertEquals(SubmitTalkEffect.ShowToast(SubmitTalkMessage.SaveFailed), viewModel.effects.flow.first())
        }

    @Test
    fun `submit on the last step submits the talk and tracks the format`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), analytics = analytics)
            completeContentAndExperience(viewModel)

            viewModel.onEvent(SubmitTalkEvent.Submit)

            assertEquals(Tracked("talk_submitted", mapOf("format" to "FullSession")), analytics.events.last())
        }

    @Test
    fun `continue on the last step submits the talk like submit does`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())
            completeContentAndExperience(viewModel)

            viewModel.onEvent(SubmitTalkEvent.Continue)

            assertEquals(SubmitTalkEffect.ShowToast(SubmitTalkMessage.Submitted), submitToast(viewModel))
            assertEquals(SubmitTalkEffect.OpenDetails(Fixtures.talkSubmissions.first().id), viewModel.effects.flow.first())
        }

    @Test
    fun `continue on the last step with an invalid link shows the link error and stays`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())
            completeContentAndExperience(viewModel)
            viewModel.onEvent(SubmitTalkEvent.SlideDeckLinkChanged("ftp://slides.example"))

            viewModel.onEvent(SubmitTalkEvent.Continue)

            assertEquals(setOf(MaterialLink.SlideDeck), viewModel.state.value.linkErrors)
            assertEquals(SubmitTalkStep.Materials, viewModel.state.value.currentStep)
        }

    @Test
    fun `a synced submit shows the submitted toast and opens the talk details`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())
            completeContentAndExperience(viewModel)

            viewModel.onEvent(SubmitTalkEvent.Submit)

            assertEquals(SubmitTalkEffect.ShowToast(SubmitTalkMessage.Submitted), submitToast(viewModel))
            assertEquals(SubmitTalkEffect.OpenDetails(Fixtures.talkSubmissions.first().id), viewModel.effects.flow.first())
        }

    @Test
    fun `a queued submit shows the queued toast and opens the talk details`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), queueSubmits = true)
            completeContentAndExperience(viewModel)

            viewModel.onEvent(SubmitTalkEvent.Submit)

            assertEquals(SubmitTalkEffect.ShowToast(SubmitTalkMessage.SubmittedQueued), submitToast(viewModel))
            assertEquals(SubmitTalkEffect.OpenDetails(Fixtures.talkSubmissions.first().id), viewModel.effects.flow.first())
        }

    @Test
    fun `a queued submit is tracked as a submitted talk`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), analytics = analytics, queueSubmits = true)
            completeContentAndExperience(viewModel)

            viewModel.onEvent(SubmitTalkEvent.Submit)

            assertEquals(Tracked("talk_submitted", mapOf("format" to "FullSession")), analytics.events.last())
        }

    @Test
    fun `a submit that the repository fails gives the submit failed toast and stays on the last step`() =
        runTest {
            val viewModel =
                viewModel(
                    draft = Fixtures.talkSubmissions.first(),
                    submitError = DomainError.Conflict(reason = "This talk has already been submitted"),
                )
            completeContentAndExperience(viewModel)

            viewModel.onEvent(SubmitTalkEvent.Submit)

            assertEquals(SubmitTalkEffect.ShowToast(SubmitTalkMessage.SubmitFailed), submitToast(viewModel))
            assertTrue(effectsAfterSubmit(viewModel).none { it is SubmitTalkEffect.OpenDetails })
            assertEquals(SubmitTalkStep.Materials, viewModel.state.value.currentStep)
        }

    @Test
    fun `submit that the repository rejects for topics jumps to the content step`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())
            completeContentAndExperience(viewModel)
            viewModel.onEvent(
                SubmitTalkEvent.TopicToggled(
                    viewModel.state.value.selectedTopics
                        .first(),
                ),
            )

            viewModel.onEvent(SubmitTalkEvent.Submit)

            assertTrue(effectsAfterSubmit(viewModel).none { it is SubmitTalkEffect.OpenDetails })
            assertEquals(SubmitTalkStep.Content, viewModel.state.value.currentStep)
            assertEquals(setOf(TalkField.Topics), viewModel.state.value.fieldErrors)
        }

    @Test
    fun `a material link that is not http or https blocks submit`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())
            completeContentAndExperience(viewModel)
            viewModel.onEvent(SubmitTalkEvent.SlideDeckLinkChanged("ftp://slides.example"))

            viewModel.onEvent(SubmitTalkEvent.Submit)

            assertTrue(effectsAfterSubmit(viewModel).none { it is SubmitTalkEffect.OpenDetails })
            assertEquals(setOf(MaterialLink.SlideDeck), viewModel.state.value.linkErrors)
        }

    @Test
    fun `back on the first step leaves the flow`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())

            viewModel.onEvent(SubmitTalkEvent.Back)

            assertEquals(SubmitTalkEffect.Close, viewModel.effects.flow.first())
        }

    @Test
    fun `continue from panel speakers is blocked without a moderator, then goes on once the author moderates`() =
        runTest {
            val viewModel = viewModel(draft = panelDraft(accepted = 2))
            viewModel.onEvent(SubmitTalkEvent.Continue)
            assertEquals(SubmitTalkStep.PanelSpeakers, viewModel.state.value.currentStep)

            viewModel.onEvent(SubmitTalkEvent.Continue)
            assertEquals(setOf(TalkField.Moderator), viewModel.state.value.fieldErrors)
            assertEquals(SubmitTalkStep.PanelSpeakers, viewModel.state.value.currentStep)

            viewModel.onEvent(SubmitTalkEvent.OwnRoleChanged(PanelRole.Moderator))
            assertTrue(
                viewModel.state.value.fieldErrors
                    .isEmpty(),
            )
            viewModel.onEvent(SubmitTalkEvent.Continue)
            assertEquals(SubmitTalkStep.Content, viewModel.state.value.currentStep)
        }

    @Test
    fun `continue from panel speakers is blocked while the panel has fewer than two panelists`() =
        runTest {
            val viewModel = viewModel(draft = panelDraft(accepted = 1))
            viewModel.onEvent(SubmitTalkEvent.Continue)
            viewModel.onEvent(SubmitTalkEvent.OwnRoleChanged(PanelRole.Moderator))

            viewModel.onEvent(SubmitTalkEvent.Continue)

            assertEquals(setOf(TalkField.Panelists), viewModel.state.value.fieldErrors)
            assertEquals(SubmitTalkStep.PanelSpeakers, viewModel.state.value.currentStep)
        }

    @Test
    fun `the panel speakers state lists the invites of the draft`() =
        runTest {
            val viewModel = viewModel(draft = panelDraft(accepted = 2))

            assertEquals(2, viewModel.state.value.invites.size)
            assertEquals(PanelRole.Panelist, viewModel.state.value.ownRole)
        }

    @Test
    fun `open invite sheet saves the draft and asks the screen to open the sheet for it`() =
        runTest {
            val draft = panelDraft(accepted = 0)
            val viewModel = viewModel(draft = draft)

            viewModel.onEvent(SubmitTalkEvent.OpenInviteSheet)

            assertEquals(SubmitTalkEffect.OpenInviteSheet(draft.id), viewModel.effects.flow.first())
        }

    @Test
    fun `retrying a failed invite invites the member again with the same role`() =
        runTest {
            val failed =
                PanelInvite(
                    member = Fixtures.members[1].summary(),
                    status = PanelInviteStatus.Pending,
                    role = PanelRole.Moderator,
                    expiresAt = Fixtures.fixedNow,
                    sync = SyncStatus.Failed(DomainError.Network),
                )
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(draft = panelDraft(accepted = 0).copy(panelists = listOf(failed)), analytics = analytics)

            viewModel.onEvent(SubmitTalkEvent.RetryInvite(failed.member.id))

            val invite =
                viewModel.state.value.invites
                    .single()
            assertEquals(failed.member.id, invite.member.id)
            assertEquals(PanelRole.Moderator, invite.role)
            assertEquals(SyncStatus.Synced, invite.sync)
            assertEquals(listOf(Tracked("panelist_invited", mapOf("role" to "Moderator", "result" to "success"))), analytics.events)
        }

    /** A stored panel draft whose first [accepted] other members have accepted as panelists. */
    private fun panelDraft(accepted: Int): TalkSubmission =
        Fixtures.talkSubmissions.first().copy(
            format = TalkFormat.Panel,
            ownRole = PanelRole.Panelist,
            panelists =
                Fixtures.members.drop(1).take(accepted).map {
                    PanelInvite(
                        member = it.summary(),
                        status = PanelInviteStatus.Accepted,
                        role = PanelRole.Panelist,
                        expiresAt = Fixtures.fixedNow,
                    )
                },
        )

    /** Fills the Pitch, Content and Experience steps of [Fixtures.talkSubmissions] first draft and leaves the viewer on Materials. */
    private fun completeContentAndExperience(viewModel: SubmitTalkViewModel) {
        viewModel.onEvent(SubmitTalkEvent.Continue)
        viewModel.onEvent(SubmitTalkEvent.TakeawayChanged(0, "One thing to take home"))
        viewModel.onEvent(SubmitTalkEvent.LevelSelected(TalkLevel.Beginner))
        viewModel.onEvent(SubmitTalkEvent.Continue)
        viewModel.onEvent(SubmitTalkEvent.Continue)
    }

    /** The first toast sent after the last step's draft saves, which the Continue steps also send. */
    private suspend fun submitToast(viewModel: SubmitTalkViewModel): SubmitTalkEffect = viewModel.effects.flow.first { it != SubmitTalkEffect.ShowToast(SubmitTalkMessage.DraftSaved) }

    /** Every effect buffered after a submit. The effect channel never closes, so this stops once nothing more arrives. */
    private suspend fun effectsAfterSubmit(viewModel: SubmitTalkViewModel): List<SubmitTalkEffect> {
        val effects = mutableListOf<SubmitTalkEffect>()
        withTimeoutOrNull(1) { viewModel.effects.flow.collect { effects += it } }
        return effects
    }

    private fun blankDraft(): TalkSubmission =
        Fixtures.talkSubmissions.first().copy(
            title = "",
            abstract = "",
            outline = "",
            level = null,
            topics = emptyList(),
        )

    /** The draft as the repository holds it after a save. */
    private suspend fun FakeTalkSubmissionRepository.saved(draft: TalkSubmission): TalkSubmission = (observeSubmission(draft.id).first() as DomainResult.Success).value

    private fun viewModel(
        draft: TalkSubmission,
        conditions: FakeConditions = FakeConditions(),
        analytics: Analytics = RecordingAnalytics(),
        session: FakeSession = FakeSession(),
        members: List<Member> = Fixtures.members,
        queueSubmits: Boolean = false,
        submitError: DomainError? = null,
        talks: FakeTalkSubmissionRepository =
            FakeTalkSubmissionRepository(
                session,
                submissions = listOf(draft),
                conditions = conditions,
                queueSubmits = queueSubmits,
                submitError = submitError,
            ),
    ): SubmitTalkViewModel =
        SubmitTalkViewModel(
            submissionId = draft.id,
            talks = talks,
            topics = FakeTopicRepository(session),
            members = FakeMemberRepository(session, members = members),
            analytics = analytics,
        )
}

/** One recorded [Analytics.track] call. */
internal data class Tracked(
    val event: String,
    val properties: Map<String, Any>,
)

/** An [Analytics] that keeps each tracked event, so tests can assert on what the flow reported. */
internal class RecordingAnalytics : Analytics {
    val events = mutableListOf<Tracked>()

    override fun track(
        event: String,
        properties: Map<String, Any>,
    ) {
        events += Tracked(event, properties)
    }

    override fun screen(
        name: String,
        properties: Map<String, Any>,
    ) = Unit
}
