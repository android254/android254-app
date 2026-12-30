package ke.kotlinke.android254.core.platform.push

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAgendaRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TimeAlertTest {
    private val context: Context = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val conditions = FakeConditions()
    private val agenda = FakeAgendaRepository(conditions = conditions)
    private val live = Fixtures.openingTalk
    private val fiveLeft = "5 minutes left"
    private val add = mapOf(5 to "+5 min", 10 to "+10 min")
    private val labels =
        TimeAlertLabels(
            channel = "Running a meetup",
            add = add,
            added = mapOf(5 to "5 more", 10 to "10 more"),
            startNext = "Start next",
            started = "Started",
            saving = "Saving",
            settled = "Already sorted",
            failed = "Try again",
        )

    @Test
    fun anAlertIsShownWithItsAnswers() {
        showTimeAlert(context, alert(), labels)

        assertEquals(fiveLeft, shown().extras.getString(Notification.EXTRA_TITLE))
        assertEquals(add.values + labels.startNext, shown().actions.map { it.title.toString() })
    }

    @Test
    fun theLastOneHasNothingToStart() {
        showTimeAlert(context, alert(canStartNext = false), labels)

        assertEquals(add.values.toList(), shown().actions.map { it.title.toString() })
    }

    @Test
    fun aNewerAlertReplacesTheOneBefore() {
        showTimeAlert(context, alert(), labels)
        showTimeAlert(context, alert(title = "Time's up"), labels)

        assertEquals("Time's up", shown().extras.getString(Notification.EXTRA_TITLE))
    }

    @Test
    fun addingTimeSavesItAndSaysSo() =
        runTest {
            agenda.start(live.eventId, live.id, moveTimes = false)

            answerTimeAlert(context, alert(), 10, agenda, labels)

            assertEquals(live.endsAt + 10.minutes, agenda.sessionsOf(live.eventId).first { it.id == live.id }.endsAt)
            assertEquals("10 more", shown().extras.getString(Notification.EXTRA_TEXT))
            assertNull(shown().actions)
        }

    @Test
    fun anAlertAnsweredBeforeSaysSo() =
        runTest {
            conditions.set(FakeConditionsState(writeFailure = DomainError.Conflict("settled")))
            agenda.start(live.eventId, live.id, moveTimes = false)

            answerTimeAlert(context, alert(), 5, agenda, labels)

            assertEquals("Already sorted", shown().extras.getString(Notification.EXTRA_TEXT))
            assertNull(shown().actions)
        }

    @Test
    fun anAnswerThatDidNotGoThroughCanBeTriedAgain() =
        runTest {
            conditions.set(FakeConditionsState(offline = true))

            answerTimeAlert(context, alert(), 5, agenda, labels)

            assertEquals("Try again", shown().extras.getString(Notification.EXTRA_TEXT))
            assertEquals(3, shown().actions.size)
        }

    @Test
    fun otherPushesAreNotAlerts() {
        val alert = alert().data

        assertNull(timeAlertOf(alert + (PUSH_TYPE to "EVENT_UPDATE")))
        assertNull(timeAlertOf(alert + (PUSH_TARGET to "nope")))
    }

    private fun shown(): Notification = notifications.allNotifications.single()

    private fun alert(
        title: String = fiveLeft,
        canStartNext: Boolean = true,
    ): TimeAlert =
        assertNotNull(
            timeAlertOf(
                mapOf(
                    PUSH_NOTIFICATION_ID to "ntf_01",
                    PUSH_TYPE to TIME_ALERT_TYPE,
                    PUSH_TITLE to title,
                    PUSH_BODY to "Wrap up",
                    PUSH_TARGET to """{"type":"RUN_DAY","id":"${live.eventId.value}","alertId":"left:1:ses_1","canStartNext":$canStartNext}""",
                ),
            ),
        )
}
