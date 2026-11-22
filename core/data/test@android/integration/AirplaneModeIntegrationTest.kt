package ke.kotlinke.android254.core.data.integration

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import ke.kotlinke.android254.core.data.attendance.OfflineFirstRsvpRepository
import ke.kotlinke.android254.core.data.di.dataModule
import ke.kotlinke.android254.core.data.events.OfflineFirstEventRepository
import ke.kotlinke.android254.core.data.fixtures.IN_PERSON_EVENT_JSON
import ke.kotlinke.android254.core.data.fixtures.IN_PERSON_TICKET_JSON
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.awaitUntil
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.data.support.quietPeriod
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.attendance.MyAttendanceDao
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.di.localModule
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.SessionDao
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.attendance.RsvpApi
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.network.di.networkModule
import ke.kotlinke.android254.core.network.events.EventsApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * R11: a ticket and its event's venue, loaded once online, are still there after the engine starts failing every request,
 * with new repository instances on the same database.
 */
class AirplaneModeIntegrationTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()

    /** Read by the mock engine on its own dispatcher, so it is volatile. */
    @Volatile
    private var online = true

    /** Every path the engine was asked for, including the requests that failed. */
    private val requests = CopyOnWriteArrayList<String>()

    private val engine =
        MockEngine { request ->
            val path = request.url.encodedPath
            requests += path
            if (!online) {
                throw IOException("Airplane mode")
            }
            val (status, body) =
                when (path) {
                    EVENT_PATH -> HttpStatusCode.OK to IN_PERSON_EVENT_JSON
                    TICKET_PATH -> HttpStatusCode.OK to IN_PERSON_TICKET_JSON
                    else -> HttpStatusCode.NotFound to "{}"
                }
            respond(
                content = body,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }

    @AfterTest
    fun tearDown() {
        stopKoin()
        database.close()
    }

    private fun startAppKoin(): Koin =
        startKoin {
            modules(
                module {
                    single<Context> { ApplicationProvider.getApplicationContext() }
                    single { NetworkConfig(BASE_URL) }
                    single { SupabaseConfig("https://auth.example.test", "test-publishable-key") }
                },
                localModule,
                networkModule,
                dataModule,
                // Declared last so these overrides win over the modules above.
                module {
                    single<Android254Database> { database }
                    single<TokenStore> { InMemoryTokenStore(SIGNED_IN_TOKENS) }
                    // Lambda: a test property, not a graph type. Both network clients pick up this engine.
                    single<HttpClientEngine> { engine }
                },
            )
        }.koin

    @Test
    fun ticketAndVenueSurviveAirplaneMode() =
        runTest {
            val koin = startAppKoin()

            // Online: load the ticket and the event once, through the app's own repositories.
            val onlineTickets = collect(koin.get<OfflineFirstRsvpRepository>().observeTicket(EVENT_ID))
            val onlineEvents = collect(koin.get<OfflineFirstEventRepository>().observeEvent(EVENT_ID))
            awaitUntil { onlineTickets.any { it is DomainResult.Success } }
            awaitUntil { onlineEvents.any { it is DomainResult.Success } }
            val ticket = ticketOf(onlineTickets)
            val event = eventOf(onlineEvents)
            assertIs<EventLocation.InPerson>(event.location)
            assertEquals(WifiInfo("Android254", "compose2027"), (event.location as EventLocation.InPerson).venue.wifi)

            // Airplane mode: every request now fails as unreachable.
            online = false
            val requestsBeforeRestart = requests.size

            // Restart: new repository instances on the same database, with the same network and DAOs.
            val restartedRsvps =
                OfflineFirstRsvpRepository(
                    rsvpApi = koin.get<RsvpApi>(),
                    attendanceDao = koin.get<MyAttendanceDao>(),
                )
            val restartedEvents =
                OfflineFirstEventRepository(
                    eventsApi = koin.get<EventsApi>(),
                    eventDao = koin.get<EventDao>(),
                    sessionDao = koin.get<SessionDao>(),
                    transactionRunner = koin.get<DatabaseTransactionRunner>(),
                    appPreferences = koin.get<AppPreferences>(),
                )
            val offlineTickets = collect(restartedRsvps.observeTicket(EVENT_ID))
            val offlineEvents = collect(restartedEvents.observeEvent(EVENT_ID))

            awaitUntil { offlineTickets.isNotEmpty() && offlineEvents.isNotEmpty() }
            // Both fetches must have been attempted and failed before a quiet period proves no failure follows.
            awaitUntil { requests.drop(requestsBeforeRestart).let { EVENT_PATH in it && TICKET_PATH in it } }
            quietPeriod()

            assertEquals(ticket, ticketOf(offlineTickets))
            assertTrue(offlineTickets.all { it is DomainResult.Success }, "Ticket flow emitted a failure: $offlineTickets")

            val offlineEvent = eventOf(offlineEvents)
            assertEquals(event.location, offlineEvent.location)
            assertTrue(offlineEvents.all { it is DomainResult.Success }, "Event flow emitted a failure: $offlineEvents")
        }

    /** Collects [flow] on the test scope into the returned list, which stays open until the test ends. */
    private fun <T> TestScope.collect(flow: Flow<T>): MutableList<T> {
        val seen = mutableListOf<T>()
        backgroundScope.launch { flow.collect { seen += it } }
        return seen
    }

    private fun ticketOf(results: List<DomainResult<Ticket>>): Ticket = (results.first { it is DomainResult.Success } as DomainResult.Success).value

    private fun eventOf(results: List<DomainResult<Event>>): Event = (results.first { it is DomainResult.Success } as DomainResult.Success).value

    private companion object {
        const val BASE_URL = "https://example.test"
        const val EVENT_PATH = "/v1/events/evt_2701"
        const val TICKET_PATH = "/v1/events/evt_2701/ticket"
        val EVENT_ID = EventId("evt_2701")
        val SIGNED_IN_TOKENS = AuthTokensDto("access", "refresh", Instant.parse("2027-01-22T18:15:00Z"), "mem_01")
    }
}
