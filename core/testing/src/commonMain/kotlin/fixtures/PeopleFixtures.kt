package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TagId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberTag
import ke.kotlinke.android254.core.domain.people.MemberTalk
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import ke.kotlinke.android254.core.domain.people.TrendingTopic
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Sample people: chapters, topics and members, plus the QR codes that identify each member. The lists are the full
 * set, and the named values are the ones tests refer to by name. Tests reach these through [Fixtures].
 */
internal object PeopleFixtures {
    private const val NAIROBI = "Nairobi"
    private const val MOMBASA = "Mombasa"

    // Chapters

    /** The Nairobi chapter, the largest in-person chapter and the default home chapter. */
    val nairobi =
        Chapter(
            id = ChapterId("chapter-nairobi"),
            name = NAIROBI,
            city = NAIROBI,
            kind = ChapterKind.City,
            memberCount = 1240,
        )

    /** A second city, only for tests that need several. Android254 meets in Nairobi. */
    val mombasa =
        Chapter(
            id = ChapterId("chapter-mombasa"),
            name = MOMBASA,
            city = MOMBASA,
            kind = ChapterKind.City,
            memberCount = 310,
        )

    /** A third city, only for tests that need several. */
    val kisumu =
        Chapter(
            id = ChapterId("chapter-kisumu"),
            name = "Kisumu",
            city = "Kisumu",
            kind = ChapterKind.City,
            memberCount = 140,
        )

    /** A fourth city, only for tests that need several. */
    val kampala =
        Chapter(
            id = ChapterId("chapter-kampala"),
            name = "Kampala",
            city = "Kampala",
            kind = ChapterKind.City,
            memberCount = 520,
        )

    /** The online chapter. It has no city, so its [Chapter.city] is null. */
    val online =
        Chapter(
            id = ChapterId("chapter-online"),
            name = "Online",
            city = null,
            kind = ChapterKind.Online,
            memberCount = 230,
        )

    /** Every chapter, in the order the app lists them. */
    val chapters: List<Chapter> = listOf(nairobi, online)

    /** Chapters in several cities, for tests of picking between them. */
    val severalChapters: List<Chapter> = listOf(nairobi, mombasa, kisumu, kampala, online)

    // Topics: the onboarding options from Figma (Variant B), grouped by category.

    /** The Jetpack Compose topic. */
    val compose = Topic(TopicId("topic-compose"), "Jetpack Compose", TopicCategoryDomain.Stack, "Declarative UI for Android")

    /** The Kotlin language topic. */
    val kotlin = Topic(TopicId("topic-kotlin"), "Kotlin 2.0+", TopicCategoryDomain.Stack, "The K2 compiler and new language features")

    /** The coroutines and Flow topic. */
    val coroutines = Topic(TopicId("topic-coroutines"), "Coroutines & Flow", TopicCategoryDomain.Stack, "Async work and reactive streams")

    /** The Kotlin Multiplatform topic. */
    val kotlinMultiplatform =
        Topic(TopicId("topic-kmp"), "Kotlin Multiplatform", TopicCategoryDomain.Stack, "Share code across Android, iOS and web")

    /** The Compose Multiplatform topic. */
    val composeMultiplatform = Topic(TopicId("topic-cmp"), "Compose Multiplatform", TopicCategoryDomain.Stack, "Compose UI beyond Android")

    /** The app architecture topic. */
    val architecture = Topic(TopicId("topic-architecture"), "Modern architecture", TopicCategoryDomain.Architecture)

    /** The local database topic. */
    val roomAndSqlDelight = Topic(TopicId("topic-room-sqldelight"), "Room & SQLDelight", TopicCategoryDomain.Architecture)

    /** The networking topic. */
    val ktorAndNetworking = Topic(TopicId("topic-ktor"), "Ktor & networking", TopicCategoryDomain.Architecture)

    /** The testing topic. */
    val testing = Topic(TopicId("topic-testing"), "Testing & CI/CD", TopicCategoryDomain.Architecture)

    /** The dependency injection topic. */
    val dependencyInjection = Topic(TopicId("topic-di"), "Dependency injection", TopicCategoryDomain.Architecture)

    /** The on-device AI topic. */
    val aiOnDevice = Topic(TopicId("topic-ai-on-device"), "AI & Gemini Nano", TopicCategoryDomain.Emerging)

    /** The performance topic. */
    val performance = Topic(TopicId("topic-performance"), "Performance & benchmarks", TopicCategoryDomain.Emerging)

    /** The Gradle build topic. */
    val gradle = Topic(TopicId("topic-gradle"), "Gradle builds", TopicCategoryDomain.Emerging)

    /** The Wear OS and foldables topic. */
    val wearOsAndFoldables = Topic(TopicId("topic-wear-foldables"), "Wear OS & foldables", TopicCategoryDomain.Emerging)

    /** The Android TV topic. It isn't an onboarding option, so it has no category. */
    val androidTv = Topic(TopicId("topic-android-tv"), "Android TV", TopicCategoryDomain.Other)

    /** Every topic, in the order the app lists them. */
    val topics: List<Topic> =
        listOf(
            compose,
            kotlin,
            coroutines,
            kotlinMultiplatform,
            composeMultiplatform,
            architecture,
            roomAndSqlDelight,
            ktorAndNetworking,
            testing,
            dependencyInjection,
            aiOnDevice,
            performance,
            gradle,
            wearOsAndFoldables,
            androidTv,
        )

    /** Topics trending in the Nairobi chapter, most talked about first. */
    val trendingTopics: List<TrendingTopic> =
        listOf(
            TrendingTopic(compose, 38),
            TrendingTopic(kotlinMultiplatform, 27),
            TrendingTopic(aiOnDevice, 19),
            TrendingTopic(gradle, 12),
        )

    // Tags

    /** The Google Developer Expert tag. */
    val gdeTag = MemberTag(TagId("gde"), "GDE")

    /** The Mentor tag, held by members who accept mentees. */
    val mentorTag = MemberTag(TagId("mentor"), "Mentor")

    /** The Speaker tag. */
    val speakerTag = MemberTag(TagId("speaker"), "Speaker")

    /** The KMP specialist tag. */
    val kmpSpecialistTag = MemberTag(TagId("kmp-specialist"), "KMP specialist")

    /** The Writer tag. */
    val writerTag = MemberTag(TagId("writer"), "Writer")

    val collaborateTag = MemberTag(TagId("collaborate"), "Open to collaborate")

    // Members

    /** The signed-in member. Home chapter Nairobi, two followed chapters and three topics. */
    val me =
        Member(
            id = MemberId("member-njeri"),
            displayName = "Njeri Mwangi",
            githubHandle = "njeri-mwangi",
            avatarUrl = avatarUrl("wambui"),
            headline = "Android engineer",
            bio = "Builds Android apps in Nairobi and helps organise the monthly meetup.",
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi, online), totalCount = 2),
            topics = CappedList(items = listOf(compose, kotlinMultiplatform, testing), totalCount = 3),
            links = listOf(ProfileLink(ProfileLinkType.GitHub, "https://github.com/njeri-mwangi")),
            tags = emptyList(),
            acceptsMentees = false,
            openToWork = false,
            joinedOn = LocalDate(2024, 3, 9),
            isOrganiser = true,
        )

    /** A Nairobi member who is looking for work. */
    val brian =
        Member(
            id = MemberId("member-brian"),
            displayName = "Brian Otieno",
            githubHandle = "brian-otieno",
            avatarUrl = avatarUrl("brian"),
            headline = "Kotlin developer",
            bio = "Backend-minded, and happiest when a Gradle build finally goes green.",
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi), totalCount = 1),
            topics = CappedList(items = listOf(kotlin, gradle), totalCount = 2),
            links = emptyList(),
            tags = listOf(speakerTag),
            acceptsMentees = false,
            openToWork = true,
            joinedOn = LocalDate(2024, 7, 21),
            isOrganiser = false,
        )

    /** A Nairobi member who works on shared Kotlin code. */
    val faith =
        Member(
            id = MemberId("member-faith"),
            displayName = "Faith Achieng",
            githubHandle = "faith-achieng",
            avatarUrl = avatarUrl("fatuma"),
            headline = "Mobile lead, KMP",
            bio = "Shares one codebase between Android and iOS, and writes about what breaks.",
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi, online), totalCount = 2),
            topics = CappedList(items = listOf(kotlinMultiplatform, architecture), totalCount = 2),
            links =
                listOf(
                    ProfileLink(ProfileLinkType.GitHub, "https://github.com/faith-achieng"),
                    ProfileLink(ProfileLinkType.LinkedIn, "https://www.linkedin.com/in/faith-achieng"),
                ),
            tags = listOf(speakerTag, mentorTag),
            acceptsMentees = true,
            openToWork = false,
            joinedOn = LocalDate(2023, 11, 2),
            isOrganiser = false,
        )

    /** A Nairobi member who tests on TV and on-device models. */
    val kevin =
        Member(
            id = MemberId("member-kevin"),
            displayName = "Kevin Kipkemboi",
            githubHandle = "kevin-kipkemboi",
            avatarUrl = avatarUrl("kiprop"),
            headline = null,
            bio = null,
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi), totalCount = 1),
            topics = CappedList(items = listOf(androidTv, testing, aiOnDevice), totalCount = 3),
            links = listOf(ProfileLink(ProfileLinkType.Website, "https://kevin.example.com")),
            tags = emptyList(),
            acceptsMentees = false,
            openToWork = true,
            joinedOn = LocalDate(2025, 1, 14),
            isOrganiser = false,
        )

    /** An online member who designs in Figma and writes Compose. */
    val zawadi =
        Member(
            id = MemberId("member-zawadi"),
            displayName = "Zawadi Hassan",
            githubHandle = "zawadi-hassan",
            avatarUrl = avatarUrl("zawadi"),
            headline = "Designer who codes Compose",
            bio = "Joins the online sessions from Mombasa and reviews a lot of talk drafts.",
            homeChapter = online,
            followedChapters = CappedList(items = listOf(online), totalCount = 1),
            topics = CappedList(items = listOf(compose, aiOnDevice), totalCount = 2),
            links = emptyList(),
            tags = emptyList(),
            acceptsMentees = false,
            openToWork = false,
            joinedOn = LocalDate(2025, 5, 30),
            isOrganiser = false,
        )

    /** A Nairobi GDE and mentor, who shares three topics with [me]. */
    val amani =
        Member(
            id = MemberId("member-amani"),
            displayName = "Amani Kimani",
            githubHandle = "amani-kimani",
            avatarUrl = avatarUrl("amani"),
            headline = "Android GDE",
            bio = "Mentors engineers moving from Java to Compose.",
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi), totalCount = 1),
            topics = CappedList(items = listOf(compose, kotlinMultiplatform, architecture), totalCount = 3),
            links = emptyList(),
            tags = listOf(gdeTag, mentorTag),
            acceptsMentees = true,
            openToWork = false,
            joinedOn = LocalDate(2023, 2, 11),
            isOrganiser = false,
        )

    /** A Nairobi member who specialises in Kotlin Multiplatform. */
    val wanjiku =
        Member(
            id = MemberId("member-wanjiku"),
            displayName = "Wanjiku Njeri",
            githubHandle = "wanjiku-njeri",
            avatarUrl = avatarUrl("wanjiru"),
            headline = "KMP engineer",
            bio = null,
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi), totalCount = 1),
            topics = CappedList(items = listOf(kotlinMultiplatform, kotlin), totalCount = 2),
            links = emptyList(),
            tags = listOf(kmpSpecialistTag),
            acceptsMentees = false,
            openToWork = false,
            joinedOn = LocalDate(2024, 5, 3),
            isOrganiser = false,
        )

    /** A Nairobi member who writes for the community publication. */
    val mercy =
        Member(
            id = MemberId("member-mercy"),
            displayName = "Mercy Chelangat",
            githubHandle = "mercy-chelangat",
            avatarUrl = avatarUrl("mercy"),
            headline = "Developer advocate",
            bio = null,
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi), totalCount = 1),
            topics = CappedList(items = listOf(compose, kotlin), totalCount = 2),
            links = emptyList(),
            tags = listOf(writerTag),
            acceptsMentees = false,
            openToWork = false,
            joinedOn = LocalDate(2024, 9, 17),
            isOrganiser = false,
        )

    /** A Nairobi mentor who has no shared topics with [me] except testing. */
    val achieng =
        Member(
            id = MemberId("member-achieng"),
            displayName = "Achieng Odhiambo",
            githubHandle = "achieng-odhiambo",
            avatarUrl = avatarUrl("achieng"),
            headline = "QA lead",
            bio = null,
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi), totalCount = 1),
            topics = CappedList(items = listOf(gradle, testing), totalCount = 2),
            links = emptyList(),
            tags = listOf(mentorTag),
            acceptsMentees = true,
            openToWork = false,
            joinedOn = LocalDate(2025, 2, 8),
            isOrganiser = false,
        )

    /** A Nairobi speaker. */
    val kevinMutua =
        Member(
            id = MemberId("member-kevin-mutua"),
            displayName = "Kevin Mutua",
            githubHandle = "kevin-mutua",
            avatarUrl = avatarUrl("otieno"),
            headline = "Android developer",
            bio = null,
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi), totalCount = 1),
            topics = CappedList(items = listOf(androidTv), totalCount = 1),
            links = emptyList(),
            tags = listOf(speakerTag),
            acceptsMentees = false,
            openToWork = false,
            joinedOn = LocalDate(2025, 6, 21),
            isOrganiser = false,
        )

    /** Every member, with [me] first. */
    val members: List<Member> = listOf(me, brian, faith, kevin, zawadi, amani, wanjiku, mercy, achieng, kevinMutua)

    // Talks

    /** Amani's upcoming talk at the 23 January 2027 meetup. */
    val amaniUpcomingTalk =
        MemberTalk(
            sessionId = SessionId("session-meetup-opening-talk"),
            eventId = EventId("event-nairobi-2027-01"),
            title = "Compose previews that earn their place",
            eventTitle = "Nairobi meetup: January 2027",
            startsAt = Instant.parse("2027-01-23T06:15:00Z"),
            minutes = 30,
        )

    /** Amani's past talk, from October 2026. */
    val amaniPastTalk =
        MemberTalk(
            sessionId = SessionId("session-nairobi-2026-10-architecture"),
            eventId = EventId("event-nairobi-2026-10"),
            title = "Architecture you can delete",
            eventTitle = "Nairobi meetup: October 2026",
            startsAt = Instant.parse("2026-10-24T06:15:00Z"),
            minutes = 25,
        )

    /** Each member's accepted talks, keyed by member ID, in no particular order. */
    val memberTalks: Map<MemberId, List<MemberTalk>> = mapOf(amani.id to listOf(amaniPastTalk, amaniUpcomingTalk))

    // Member codes

    private fun memberCode(member: Member): String = "kke254:member:${member.githubHandle}"

    /** The QR payload that identifies the signed-in member. */
    val meCode: String = memberCode(me)

    /** The QR payload for each member, keyed by member ID. */
    val memberCodes: Map<MemberId, String> = members.associate { it.id to memberCode(it) }
}
