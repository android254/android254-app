package ke.kotlinke.android254.feature.people.impl

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TagId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.MemberTag
import ke.kotlinke.android254.core.domain.people.MemberTalk
import ke.kotlinke.android254.core.domain.people.Topic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

private val labels =
    PeopleLabels(
        openToWork = "OPEN TO WORK",
        sharedCount = "{count} SHARED",
        sharedTopicsOne = "1 shared topic",
        sharedTopicsMany = "{count} shared topics",
        upcoming = "UPCOMING",
        past = "PAST",
        minutes = "{count} min",
    )

private val gde = MemberTag(TagId("gde"), "GDE")
private val mentor = MemberTag(TagId("mentor"), "Mentor")
private val unknown = MemberTag(TagId("rust-evangelist"), "Rust Evangelist")
private val now = Instant.parse("2026-11-20T10:00:00Z")

private fun talk(startsAt: String) =
    MemberTalk(
        sessionId = SessionId("s1"),
        eventId = EventId("e1"),
        title = "Compose",
        eventTitle = "Android254 January Meetup",
        startsAt = Instant.parse(startsAt),
        minutes = 30,
    )

class PeopleTextTest {
    @Test
    fun overlineJoinsOpenToWorkTagsAndShared() {
        assertEquals("OPEN TO WORK · GDE · MENTOR · 3 SHARED", memberOverline(listOf(gde, mentor), true, 3, labels))
    }

    @Test
    fun overlineSkipsWhatIsAbsent() {
        assertEquals("GDE", memberOverline(listOf(gde), false, 0, labels))
        assertEquals("OPEN TO WORK", memberOverline(emptyList(), true, 0, labels))
        assertEquals("2 SHARED", memberOverline(emptyList(), false, 2, labels))
    }

    @Test
    fun overlineIsNullWhenEmpty() {
        assertNull(memberOverline(emptyList(), false, 0, labels))
    }

    @Test
    fun cardOverlineIsFirstTagOrNull() {
        assertEquals("GDE", cardOverline(listOf(gde, mentor)))
        assertNull(cardOverline(emptyList()))
    }

    @Test
    fun sharedTopicsLinePluralNamesFirstTwo() {
        val topics = listOf("Compose", "KMP", "Testing").map { Topic(TopicId(it), it) }
        assertEquals("3 shared topics · Compose, KMP", sharedTopicsLine(topics, labels))
    }

    @Test
    fun sharedTopicsLineSingular() {
        assertEquals("1 shared topic · Compose", sharedTopicsLine(listOf(Topic(TopicId("c"), "Compose")), labels))
    }

    @Test
    fun tagBadgeKeepsLabelsAsSent() {
        assertEquals("GDE · Mentor", tagBadge(listOf(gde, mentor)))
        assertEquals("Rust Evangelist", tagBadge(listOf(unknown)))
        assertNull(tagBadge(emptyList()))
    }

    @Test
    fun upcomingTalkShowsDay() {
        assertEquals("UPCOMING · 24 JAN", talkOverline(talk("2027-01-24T09:00:00Z"), now, labels))
    }

    @Test
    fun pastTalkShowsMonthAndYear() {
        assertEquals("PAST · OCT 2026", talkOverline(talk("2026-10-24T09:00:00Z"), now, labels))
    }

    @Test
    fun talkDateUsesEastAfricaTime() {
        assertEquals("UPCOMING · 25 JAN", talkOverline(talk("2027-01-24T21:00:00Z"), now, labels))
    }

    @Test
    fun talkStartingNowIsUpcoming() {
        assertEquals("UPCOMING · 20 NOV", talkOverline(talk("2026-11-20T10:00:00Z"), now, labels))
    }

    @Test
    fun talkMetaShowsEventAndLength() {
        assertEquals("Android254 January Meetup · 30 min", talkMeta(talk("2027-01-24T09:00:00Z"), labels))
    }
}
