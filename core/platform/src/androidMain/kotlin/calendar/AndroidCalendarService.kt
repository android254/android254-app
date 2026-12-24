package ke.kotlinke.android254.core.platform.calendar

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.core.content.FileProvider
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

class AndroidCalendarService(
    private val context: Context,
    private val icsCalendarFileBuilder: IcsCalendarFileBuilder,
) : CalendarService {
    override suspend fun addEvent(event: Event): DomainResult<Boolean> {
        val uri =
            try {
                withContext(Dispatchers.IO) {
                    val directory = File(context.cacheDir, "calendar").apply { mkdirs() }
                    val file = File(directory, "${event.id.value}.ics")
                    file.writeText(icsCalendarFileBuilder.build(event))
                    FileProvider.getUriForFile(context, "${context.packageName}.calendar", file)
                }
            } catch (exception: IOException) {
                return DomainResult.Failure(DomainError.Unknown(exception.message))
            } catch (exception: IllegalArgumentException) {
                return DomainResult.Failure(DomainError.Unknown(exception.message))
            }

        val view =
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/calendar")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        return try {
            context.startActivity(view)
            DomainResult.Success(true)
        } catch (_: ActivityNotFoundException) {
            insertEvent(event)
        } catch (_: SecurityException) {
            insertEvent(event)
        }
    }

    private fun insertEvent(event: Event): DomainResult<Boolean> {
        val location =
            when (val where = event.location) {
                is EventLocation.InPerson -> "${where.venue.name}, ${where.venue.address}"
                is EventLocation.Online -> "Online"
            }
        val insert =
            Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, event.title)
                putExtra(CalendarContract.Events.EVENT_LOCATION, location)
                putExtra(CalendarContract.Events.DESCRIPTION, event.description)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startsAt.toEpochMilliseconds())
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endsAt.toEpochMilliseconds())
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        return try {
            context.startActivity(insert)
            DomainResult.Success(true)
        } catch (_: ActivityNotFoundException) {
            DomainResult.Failure(DomainError.NotFound)
        } catch (exception: SecurityException) {
            DomainResult.Failure(DomainError.Unknown(exception.message))
        }
    }
}
