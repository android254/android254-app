package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import ke.kotlinke.android254.core.domain.people.TrendingTopic
import kotlinx.datetime.LocalDate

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

    /** The Mombasa chapter, which meets on the coast. */
    val mombasa =
        Chapter(
            id = ChapterId("chapter-mombasa"),
            name = MOMBASA,
            city = MOMBASA,
            kind = ChapterKind.City,
            memberCount = 310,
        )

    /** The Kisumu chapter, which meets by the lake. */
    val kisumu =
        Chapter(
            id = ChapterId("chapter-kisumu"),
            name = "Kisumu",
            city = "Kisumu",
            kind = ChapterKind.City,
            memberCount = 140,
        )

    /** The Kampala chapter, run with the Kotlin Uganda partner community. */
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
    val chapters: List<Chapter> = listOf(nairobi, mombasa, kisumu, kampala, online)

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

    // Members

    /** The signed-in member. Home chapter Nairobi, two followed chapters and three topics. */
    val me =
        Member(
            id = MemberId("member-njeri"),
            displayName = "Njeri Mwangi",
            githubHandle = "njeri-mwangi",
            avatarUrl = null,
            headline = "Android engineer",
            bio = "Builds Android apps in Nairobi and helps organise the monthly meetup.",
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi, online), totalCount = 2),
            topics = CappedList(items = listOf(compose, kotlinMultiplatform, testing), totalCount = 3),
            links = listOf(ProfileLink(ProfileLinkType.GitHub, "https://github.com/njeri-mwangi")),
            openToWork = false,
            joinedOn = LocalDate(2024, 3, 9),
        )

    /** A Nairobi member who is looking for work. */
    val brian =
        Member(
            id = MemberId("member-brian"),
            displayName = "Brian Otieno",
            githubHandle = "brian-otieno",
            avatarUrl = null,
            headline = "Kotlin developer",
            bio = "Backend-minded, and happiest when a Gradle build finally goes green.",
            homeChapter = nairobi,
            followedChapters = CappedList(items = listOf(nairobi), totalCount = 1),
            topics = CappedList(items = listOf(kotlin, gradle), totalCount = 2),
            links = emptyList(),
            openToWork = true,
            joinedOn = LocalDate(2024, 7, 21),
        )

    /** A Mombasa member who works on shared Kotlin code. */
    val faith =
        Member(
            id = MemberId("member-faith"),
            displayName = "Faith Achieng",
            githubHandle = "faith-achieng",
            avatarUrl = null,
            headline = "Mobile lead, KMP",
            bio = "Shares one codebase between Android and iOS, and writes about what breaks.",
            homeChapter = mombasa,
            followedChapters = CappedList(items = listOf(mombasa, online), totalCount = 2),
            topics = CappedList(items = listOf(kotlinMultiplatform, architecture), totalCount = 2),
            links =
                listOf(
                    ProfileLink(ProfileLinkType.GitHub, "https://github.com/faith-achieng"),
                    ProfileLink(ProfileLinkType.LinkedIn, "https://www.linkedin.com/in/faith-achieng"),
                ),
            openToWork = false,
            joinedOn = LocalDate(2023, 11, 2),
        )

    /** A Kisumu member who tests on TV and on-device models. */
    val kevin =
        Member(
            id = MemberId("member-kevin"),
            displayName = "Kevin Kipkemboi",
            githubHandle = "kevin-kipkemboi",
            avatarUrl = null,
            headline = null,
            bio = null,
            homeChapter = kisumu,
            followedChapters = CappedList(items = listOf(kisumu), totalCount = 1),
            topics = CappedList(items = listOf(androidTv, testing, aiOnDevice), totalCount = 3),
            links = listOf(ProfileLink(ProfileLinkType.Website, "https://kevin.example.com")),
            openToWork = true,
            joinedOn = LocalDate(2025, 1, 14),
        )

    /** An online member who designs in Figma and writes Compose. */
    val zawadi =
        Member(
            id = MemberId("member-zawadi"),
            displayName = "Zawadi Hassan",
            githubHandle = "zawadi-hassan",
            avatarUrl = null,
            headline = "Designer who codes Compose",
            bio = "Joins the online sessions from Mombasa and reviews a lot of talk drafts.",
            homeChapter = online,
            followedChapters = CappedList(items = listOf(online), totalCount = 1),
            topics = CappedList(items = listOf(compose, aiOnDevice), totalCount = 2),
            links = emptyList(),
            openToWork = false,
            joinedOn = LocalDate(2025, 5, 30),
        )

    /** Every member, with [me] first. */
    val members: List<Member> = listOf(me, brian, faith, kevin, zawadi)

    // Member codes

    private fun memberCode(member: Member): String = "kke254:member:${member.githubHandle}"

    /** The QR payload that identifies the signed-in member. */
    val meCode: String = memberCode(me)

    /** The QR payload for each member, keyed by member ID. */
    val memberCodes: Map<MemberId, String> = members.associate { it.id to memberCode(it) }
}
