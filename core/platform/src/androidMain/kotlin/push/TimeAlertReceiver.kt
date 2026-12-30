package ke.kotlinke.android254.core.platform.push

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatformTools
import kotlin.time.Duration.Companion.seconds

// Android stops a receiver that takes much longer than this.
private val ANSWER_WITHIN = 8.seconds

class TimeAlertReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val alert = timeAlertOf(intent.pushData()) ?: return
        val agenda = KoinPlatformTools.defaultContext().getOrNull()?.get<AgendaRepository>() ?: return
        val minutes = intent.getIntExtra(TIME_ALERT_ADD_MINUTES, 0).takeIf { it > 0 }
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                answerTimeAlert(context, alert, minutes, agenda, timeAlertLabels())
            } finally {
                pending.finish()
            }
        }
    }
}

internal suspend fun answerTimeAlert(
    context: Context,
    alert: TimeAlert,
    minutes: Int?,
    agenda: AgendaRepository,
    labels: TimeAlertLabels,
) {
    showTimeAlertStatus(context, alert, labels, labels.saving, finished = false)
    val result = withTimeoutOrNull(ANSWER_WITHIN) { agenda.answerTimeAlert(EventId(alert.eventId), alert.alertId, minutes) }
    when {
        result is DomainResult.Success -> showTimeAlertStatus(context, alert, labels, labels.added[minutes] ?: labels.started, finished = true)
        result is DomainResult.Failure && result.error is DomainError.Conflict -> showTimeAlertStatus(context, alert, labels, labels.settled, finished = true)
        else -> showTimeAlertFailure(context, alert, labels)
    }
}

private fun Intent.pushData(): Map<String, String> =
    listOf(PUSH_NOTIFICATION_ID, PUSH_TYPE, PUSH_TARGET, PUSH_TITLE, PUSH_BODY)
        .mapNotNull { key -> getStringExtra(key)?.let { key to it } }
        .toMap()
