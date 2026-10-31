package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

class FakeTalkSubmissionRepositoryTest {
    @Test
    fun `submit fails with Validation while the draft is missing fields`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            val result = repository.submit(Fixtures.draftTalk.id)

            val failure = assertIs<DomainResult.Failure>(result)
            assertIs<DomainError.Validation>(failure.error)
        }

    @Test
    fun `submit returns a Submitted talk once saveDraft fills the missing fields`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val complete =
                Fixtures.draftTalk.copy(
                    outline = "Three previews, one bad one, and a rule for choosing.",
                    level = TalkLevel.Beginner,
                )
            repository.saveDraft(complete)

            val submitted = assertIs<DomainResult.Success<TalkSubmission>>(repository.submit(complete.id)).value

            assertIs<TalkSubmissionStatus.Submitted>(submitted.status)
        }

    @Test
    fun `saveDraft gives a new draft an ID that no submission uses`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val existingIds = Fixtures.talkSubmissions.map { it.id }.toSet()
            val fresh = Fixtures.draftTalk.copy(id = TalkSubmissionId("talk-unsaved-draft"))

            val saved = assertIs<DomainResult.Success<TalkSubmission>>(repository.saveDraft(fresh)).value

            assertIs<TalkSubmissionStatus.Draft>(saved.status)
            assertFalse(saved.id in existingIds)
        }

    @Test
    fun `submit fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession(AuthState.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.submit(Fixtures.draftTalk.id),
            )
        }

    @Test
    fun `saveDraft fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession(AuthState.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.saveDraft(Fixtures.draftTalk),
            )
        }
}
